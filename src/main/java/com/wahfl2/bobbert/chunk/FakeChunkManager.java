package com.wahfl2.bobbert.chunk;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

import javax.annotation.Nullable;

import com.wahfl2.bobbert.Bobbert;
import com.wahfl2.bobbert.compat.LoadedMods;
import com.wahfl2.bobbert.compat.angelica.ChunkStatus;
import com.wahfl2.bobbert.compat.angelica.ChunkTrackerHolderWrapper;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.storage.ISaveFormat;
import net.minecraft.world.storage.ISaveHandler;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;

import com.wahfl2.bobbert.BobbertConfig;
import com.wahfl2.bobbert.util.ChunkPos;


public class FakeChunkManager {

    private static final String FALLBACK_LEVEL_NAME = "bobby-fallback";
    private static final Minecraft client = Minecraft.getMinecraft();
    /** The highest distance at which servers send chunks. */
    private static final int MAX_SERVER_DISTANCE = 32;
    /** After a teleport, the chunks of the old place may take up to an eighth of the memory. A chunk needs about 100 KB. */
    private static final long MAX_WAITING_TO_UNLOAD = Runtime.getRuntime()
        .maxMemory() / 8 / 100_000;
    /** So that walking back and forth does not change the same chunks again and again. */
    private static final int SIMPLIFY_MARGIN = 4;
    private static final long REVIVE_NANOS = 500_000_000L;
    /** Some tile entities never get data. After this long, a chunk is as complete as it will ever be. */
    static final long MAX_DATA_NANOS = 6_000_000_000L;

    /** The manager of the current world, for the mesh builder threads. */
    private static volatile @Nullable FakeChunkManager current;
    /** The one before that, until the game has left its world. */
    private static @Nullable FakeChunkManager last;
    /** {@link #everFake} of the last world, as the mesh builder threads may still be busy with it. */
    private static volatile Set<Long> lastFake = Collections.emptySet();

    private final WorldClient world;
    private final ChunkProviderClient clientChunkManager;
    private final File cacheFolder;
    private volatile FakeChunkStorage storage;
    private final FakeChunkStorage fallbackStorage;

    private final Long2ObjectMap<Chunk> fakeChunks = Long2ObjectMaps.synchronize(new Long2ObjectOpenHashMap<>());
    // Every chunk that was fake at some point. A mesh build can still be running on the fake version of a chunk just
    // after the real one replaced it.
    private final Set<Long> everFake = ConcurrentHashMap.newKeySet();
    private final Set<Block> skippedBlocks = ConcurrentHashMap.newKeySet();
    // The fake chunks that came from the disk. The others are real chunks that the server unloaded.
    private final Set<Long> fromDisk = ConcurrentHashMap.newKeySet();
    // The real chunk that is being unloaded
    private @Nullable Chunk unloading;
    private ChunkSaver saver;
    private @Nullable UUID serverId;
    // Unloaded chunks whose tile entities are about to be told so by the world, and when that happened
    private final Deque<Pair<Chunk, Long>> justUnloaded = new ArrayDeque<>();
    private final Map<Long, Arrival> arrivals = new ConcurrentHashMap<>();
    /** When the real chunks came in. */
    private final Long2LongMap realSince = new Long2LongOpenHashMap();
    private int centerX, centerZ;
    // Below 0 while there is no known position, so that not even the chunk at 0, 0 counts as already in range
    private int viewDistance = -1;
    /** The option as it was when the chunks were last checked. */
    private int simpleUndergroundDistance;
    private final Long2LongMap toBeUnloaded = new Long2LongOpenHashMap();
    // Contains chunks in order to be unloaded. We keep the chunk and time so we can cross-reference it with
    // [toBeUnloaded] to see if the entry has since been removed / the time reset. This way we do not need
    // to remove entries from the middle of the queue.
    private final Deque<Pair<Long, Long>> unloadQueue = new ArrayDeque<>();

    // Reading is what takes the longest at large render distances
    private static final int LOADING_THREADS = Math.max(
        4,
        Runtime.getRuntime()
            .availableProcessors() / 2);
    private static final ExecutorService loadExecutor = Executors
        .newFixedThreadPool(LOADING_THREADS, ChunkSaver.backgroundThreads("loading"));
    private final Long2ObjectMap<LoadingJob> loadingJobs = new Long2ObjectOpenHashMap<>();
    private final Queue<LoadingJob> finishedJobs = new ConcurrentLinkedQueue<>();
    // Chunks that are far away now, with the sections that nobody can see any more
    private final Queue<Pair<Chunk, Integer>> toSimplify = new ConcurrentLinkedQueue<>();

    public static @Nullable FakeChunkManager create(WorldClient world, ChunkProviderClient provider) {
        boolean active = BobbertConfig.enabled
            && (client.getIntegratedServer() == null || BobbertConfig.viewDistanceOverwrite != 0);
        closeCurrent();
        current = active ? new FakeChunkManager(world, provider) : null;
        return current;
    }

    private FakeChunkManager(WorldClient world, ChunkProviderClient clientChunkManager) {
        this.world = world;
        this.clientChunkManager = clientChunkManager;

        cacheFolder = client.mcDataDir.toPath()
            .resolve(".bobby")
            .resolve(getCurrentWorldOrServerName())
            .toFile();
        openStorage(getServerId());

        FakeChunkStorage fallbackStorage = null;
        ISaveFormat levelStorage = client.getSaveLoader();
        if (levelStorage.canLoadWorld(FALLBACK_LEVEL_NAME)) {
            ISaveHandler handler = levelStorage.getSaveLoader(FALLBACK_LEVEL_NAME, false);
            File worldDirectory = handler.getWorldDirectory();
            if (world.provider.getSaveFolder() != null)
                worldDirectory = new File(worldDirectory, world.provider.getSaveFolder());
            fallbackStorage = FakeChunkStorage.getFor(worldDirectory);
        }
        this.fallbackStorage = fallbackStorage;
    }

    private static @Nullable UUID getServerId() {
        return client.getIntegratedServer() == null ? ServerId.get() : null;
    }

    private void openStorage(@Nullable UUID id) {
        serverId = id;
        String folder = ServerId.getFolder(cacheFolder, id) + "/DIM" + world.provider.dimensionId;
        FakeChunkStorage opened = FakeChunkStorage.getFor(new File(cacheFolder, folder));
        storage = opened;
        saver = new ChunkSaver(opened);
        int days = BobbertConfig.deleteAfterDays, maxMegabytes = BobbertConfig.maxCacheMegabytes;
        if (days > 0 || maxMegabytes > 0) {
            ChunkSaver.runInBackground(() -> RegionFiles.closeAll(() -> opened.deleteOld(cacheFolder, days, maxMegabytes)));
        }
    }

    /** The server tells its id just after joining, when chunks of another one may be shown already. */
    private void checkServerId() {
        UUID id = getServerId();
        if (Objects.equals(id, serverId)) return;
        File oldFolder = new File(cacheFolder, ServerId.getFolder(cacheFolder, serverId));
        if (oldFolder.equals(new File(cacheFolder, ServerId.getFolder(cacheFolder, id)))) {
            serverId = id;
            return;
        }
        saver.finish();
        loadingJobs.values()
            .forEach(job -> job.cancelled = true);
        loadingJobs.clear();
        for (long pos : new ArrayList<>(fromDisk)) {
            unload(ChunkPos.getPackedX(pos), ChunkPos.getPackedZ(pos));
        }
        openStorage(id);
        // Everything in range is new
        viewDistance = -1;
    }

    public Chunk getChunk(int x, int z) {
        return fakeChunks.get(ChunkPos.toLong(x, z));
    }

    /** Writes what is still waiting to be cached. */
    public static void closeCurrent() {
        FakeChunkManager manager = current;
        current = null;
        if (manager != null) {
            if (BobbertConfig.cacheOnLeave) {
                manager.saveLoadedChunks();
            }
            manager.saver.finish();
            // These would keep the next world waiting
            manager.loadingJobs.values()
                .forEach(job -> job.cancelled = true);
            last = manager;
            lastFake = manager.everFake;
        }
    }

    /** The renderer holds on to the last world until the next one, which would keep all of its chunks in memory. */
    public static void dropLast() {
        FakeChunkManager manager = last;
        if (manager == null) return;
        last = null;
        ArrivingChunk.forget();
        DistantFoliage.stop();
        manager.fakeChunks.clear();
        manager.fromDisk.clear();
        manager.arrivals.clear();
        manager.justUnloaded.clear();
        manager.loadingJobs.clear();
        manager.finishedJobs.clear();
        manager.toSimplify.clear();
        ParticleGenerators.clear();
    }

    private void saveLoadedChunks() {
        for (int x = centerX - MAX_SERVER_DISTANCE; x <= centerX + MAX_SERVER_DISTANCE; x++) {
            for (int z = centerZ - MAX_SERVER_DISTANCE; z <= centerZ + MAX_SERVER_DISTANCE; z++) {
                long pos = ChunkPos.toLong(x, z);
                Chunk chunk = (Chunk) clientChunkManager.chunkMapping.getValueByKey(pos);
                // An arrival still waits for its tile entities, the cached version is the better one
                if (chunk != null && !arrivals.containsKey(pos) && !isWaitingForData(chunk)) {
                    saver.add(chunk);
                }
            }
        }
    }

    public static boolean isShown(int chunkX, int chunkZ) {
        FakeChunkManager manager = current;
        return manager != null && manager.getChunk(chunkX, chunkZ) != null;
    }

    public static boolean isFromDisk(int chunkX, int chunkZ) {
        FakeChunkManager manager = current;
        return manager != null && manager.fromDisk.contains(ChunkPos.toLong(chunkX, chunkZ));
    }

    /** Whether the blocks of a real chunk are coming in where a fake one was shown until now. */
    public static boolean isReplacingFake(int chunkX, int chunkZ) {
        Arrival arrival = getArrival(chunkX, chunkZ);
        return arrival != null && !arrival.hasBlocks();
    }

    /** Whether this section has to keep its mesh for now. It is drawn again later. */
    public static boolean holdRebuild(int chunkX, int sectionY, int chunkZ) {
        Arrival arrival = getArrival(chunkX, chunkZ);
        if (arrival == null) return false;
        arrival.hold(sectionY);
        return true;
    }

    private static @Nullable Arrival getArrival(int chunkX, int chunkZ) {
        FakeChunkManager manager = current;
        return manager == null || manager.arrivals.isEmpty() ? null
            : manager.arrivals.get(ChunkPos.toLong(chunkX, chunkZ));
    }

    static void runInBackground(Runnable task) {
        loadExecutor.execute(task);
    }

    /** Whether the block or a direct neighbour is, or recently was, in a fake chunk. */
    public static boolean wasFakeNear(int x, int z) {
        FakeChunkManager manager = current;
        return manager != null && isNear(manager.everFake, x, z) || isNear(lastFake, x, z);
    }

    private static boolean isNear(Set<Long> chunks, int x, int z) {
        for (int cx = (x - 1) >> 4; cx <= (x + 1) >> 4; cx++) {
            for (int cz = (z - 1) >> 4; cz <= (z + 1) >> 4; cz++) {
                if (chunks.contains(ChunkPos.toLong(cx, cz))) return true;
            }
        }
        return false;
    }

    public static void logSkippedBlock(Block block, int x, int y, int z, Throwable e) {
        FakeChunkManager manager = current;
        if (manager != null && manager.skippedBlocks.add(block)) {
            Bobbert.LOG.warn(
                "Skipped drawing {} at {}, {}, {} in or next to a cached chunk (logged once per block)",
                block.getUnlocalizedName(),
                x,
                y,
                z,
                e);
        }
    }

    public void onRealChunkLoading(int x, int z) {
        // The renderer keeps its sections, they are rebuilt once the real blocks are in.
        cancelLoad(x, z);
        long pos = ChunkPos.toLong(x, z);
        realSince.put(pos, System.nanoTime());
        fromDisk.remove(pos);
        boolean near = Math.abs(x - centerX) <= 1 && Math.abs(z - centerZ) <= 1;
        Chunk fake = fakeChunks.remove(pos);
        if (fake != null && LoadedMods.ANGELICA && !near) {
            arrivals.put(pos, new Arrival(fake));
        }
    }

    public void beforeRealChunkUnload(int x, int z) {
        unloading = (Chunk) clientChunkManager.chunkMapping.getValueByKey(ChunkPos.toLong(x, z));
    }

    public void afterRealChunkUnload(int x, int z) {
        Chunk chunk = unloading;
        unloading = null;
        if (chunk != null) {
            boolean complete = !isWaitingForData(chunk);
            realSince.remove(ChunkPos.toLong(x, z));
            Arrival arrival = arrivals.remove(ChunkPos.toLong(x, z));
            if (arrival != null && !arrival.hasAllTileEntities(chunk)) {
                // Gone again before its tile entities were in, the old version is the better one
                chunk = arrival.fake;
            } else if (complete) {
                saver.add(chunk);
            }
            if (Math.abs(x - centerX) <= viewDistance && Math.abs(z - centerZ) <= viewDistance) {
                showUnloaded(chunk);
                // Its redraw was still being held back, so its mesh is the one of the old version
                if (arrival != null && chunk != arrival.fake) arrival.redraw(world);
            }
        } else if (getChunk(x, z) != null) {
            // There was no real chunk, so this unload went to our fake one, which is still here.
            notifyAdded(x, z);
        }
    }

    private boolean isWaitingForData(Chunk chunk) {
        long since = realSince.get(ChunkPos.toLong(chunk.xPosition, chunk.zPosition));
        if (LoadedMods.ANGELICA && System.nanoTime() - since < MAX_DATA_NANOS) {
            for (Object tile : chunk.chunkTileEntityMap.values()) {
                if (ChunkTrackerHolderWrapper.isWaitingForData((TileEntity) tile)) return true;
            }
        }
        return false;
    }

    /** Keeps showing the chunk itself. Its mesh is still right, so nothing is redrawn. */
    private void showUnloaded(Chunk chunk) {
        show(chunk);
        justUnloaded.add(new ImmutablePair<>(chunk, System.nanoTime()));
    }

    private void show(Chunk chunk) {
        long pos = ChunkPos.toLong(chunk.xPosition, chunk.zPosition);
        everFake.add(pos);
        fakeChunks.put(pos, chunk);
        ParticleGenerators.add(chunk);
        notifyAdded(chunk.xPosition, chunk.zPosition);
    }

    private void redraw(int x, int z) {
        world.markBlockRangeForRenderUpdate(x * 16, 0, z * 16, x * 16 + 15, 256, z * 16 + 15);
    }

    private void redrawSections(int x, int z, int sections) {
        for (int i = 0; i < 16; i++) {
            if ((sections >> i & 1) != 0) {
                world.markBlockRangeForRenderUpdate(x, i << 4, z, x + 15, (i << 4) + 15, z + 15);
            }
        }
    }

    private void finishArrivals() {
        for (Map.Entry<Long, Arrival> entry : arrivals.entrySet()) {
            int x = ChunkPos.getPackedX(entry.getKey()), z = ChunkPos.getPackedZ(entry.getKey());
            Arrival arrival = entry.getValue();
            if (arrival.update(world.getChunkFromChunkCoords(x, z))) {
                arrivals.remove(entry.getKey());
                arrival.redraw(world);
            }
        }
    }

    /**
     * Some tile entities invalidate themselves when their chunk unloads, which the world tells them in its next tick.
     * The chunk would drop those, so this has to run right after that and before anything is drawn.
     */
    public static void reviveTileEntities() {
        FakeChunkManager manager = current;
        if (manager == null) return;
        long now = System.nanoTime();
        Iterator<Pair<Chunk, Long>> iterator = manager.justUnloaded.iterator();
        while (iterator.hasNext()) {
            Pair<Chunk, Long> entry = iterator.next();
            Chunk chunk = entry.getLeft();
            if (manager.getChunk(chunk.xPosition, chunk.zPosition) == chunk) {
                for (Object tile : chunk.chunkTileEntityMap.values()) {
                    ((TileEntity) tile).tileEntityInvalid = false;
                }
                if (now - entry.getRight() < REVIVE_NANOS) continue;
            }
            iterator.remove();
        }
    }

    public static void tickParticleGenerators() {
        FakeChunkManager manager = current;
        if (manager != null) ParticleGenerators.tick(manager);
    }

    private void notifyAdded(int x, int z) {
        if (LoadedMods.ANGELICA) {
            ChunkTrackerHolderWrapper.get(world)
                .onChunkStatusAdded(x, z, ChunkStatus.FLAG_ALL);
        }
    }

    public void update(BooleanSupplier shouldKeepTicking) {
        EntityPlayerSP player = client.thePlayer;
        // Until the server has sent the position, the player is somewhere else
        if (player == null || viewDistance < 0 && client.currentScreen instanceof GuiDownloadTerrain) {
            return;
        }

        checkServerId();
        finishArrivals();
        simplifyFar();

        long time = System.nanoTime() / 1000000L;

        int oldCenterX = this.centerX;
        int oldCenterZ = this.centerZ;
        int oldViewDistance = this.viewDistance;
        int newCenterX = MathHelper.floor_double(player.posX) >> 4;
        int newCenterZ = MathHelper.floor_double(player.posZ) >> 4;
        int newViewDistance = client.gameSettings.renderDistanceChunks;
        if (oldCenterX != newCenterX || oldCenterZ != newCenterZ
            || oldViewDistance != newViewDistance
            || simpleUndergroundDistance != BobbertConfig.simpleUndergroundDistance
            || DistantFoliage.isChanged()) {
            // Firstly check which chunks can be unloaded / cancelled
            for (int x = oldCenterX - oldViewDistance; x <= oldCenterX + oldViewDistance; x++) {
                boolean xOutsideNew = x < newCenterX - newViewDistance || x > newCenterX + newViewDistance;
                for (int z = oldCenterZ - oldViewDistance; z <= oldCenterZ + oldViewDistance; z++) {
                    boolean zOutsideNew = z < newCenterZ - newViewDistance || z > newCenterZ + newViewDistance;
                    if (xOutsideNew || zOutsideNew) {
                        cancelLoad(x, z);
                        long chunkPos = ChunkPos.toLong(x, z);
                        if (!fakeChunks.containsKey(chunkPos)) continue;
                        toBeUnloaded.put(chunkPos, time);
                        unloadQueue.add(new ImmutablePair<>(chunkPos, time));
                    }
                }
            }

            // Then check which one we need to load
            List<LoadingJob> newJobs = new ArrayList<>();
            for (int x = newCenterX - newViewDistance; x <= newCenterX + newViewDistance; x++) {
                boolean xOutsideOld = x < oldCenterX - oldViewDistance || x > oldCenterX + oldViewDistance;
                for (int z = newCenterZ - newViewDistance; z <= newCenterZ + newViewDistance; z++) {
                    boolean zOutsideOld = z < oldCenterZ - oldViewDistance || z > oldCenterZ + oldViewDistance;
                    if (xOutsideOld || zOutsideOld) {
                        long chunkPos = ChunkPos.toLong(x, z);

                        // We want this chunk, so don't unload it if it's still here
                        toBeUnloaded.remove(chunkPos);
                        // Not removing it from [unloadQueue], we check [toBeUnloaded] when we poll it.

                        // If there already is a chunk loaded, there's nothing to do
                        if (clientChunkManager.chunkMapping.containsItem(chunkPos)
                            || fakeChunks.containsKey(chunkPos)) {
                            continue;
                        }

                        // Not written yet, so the disk has an older version at best
                        Chunk unsaved = saver.getUnsaved(chunkPos);
                        if (unsaved != null) {
                            showUnloaded(unsaved);
                            redraw(x, z);
                            continue;
                        }

                        // All good, load it
                        LoadingJob loadingJob = new LoadingJob(
                            x,
                            z,
                            isBeyond(BobbertConfig.simpleUndergroundDistance, x - newCenterX, z - newCenterZ));
                        loadingJobs.put(chunkPos, loadingJob);
                        newJobs.add(loadingJob);
                    }
                }
            }

            updateUnderground(newCenterX, newCenterZ, newJobs);
            DistantFoliage.update(newCenterX, newCenterZ, viewDistance >= 0);

            // Nearest first
            newJobs.sort(Comparator.comparingInt(job -> {
                int dx = job.x - newCenterX, dz = job.z - newCenterZ;
                return dx * dx + dz * dz;
            }));
            newJobs.forEach(loadExecutor::execute);

            this.centerX = newCenterX;
            this.centerZ = newCenterZ;
            this.viewDistance = newViewDistance;
        }

        // Anything remaining in the set is no longer needed and can now be unloaded
        long unloadTime = time - BobbertConfig.unloadDelaySecs * 1000L;
        int countSinceLastThrottleCheck = 0;
        while (true) {
            Pair<Long, Long> next = unloadQueue.pollFirst();
            if (next == null) {
                break;
            }
            long chunkPos = next.getLeft();
            long queuedTime = next.getRight();

            if (queuedTime > unloadTime && toBeUnloaded.size() <= MAX_WAITING_TO_UNLOAD) {
                // Unload is still being delayed, put the entry back into the queue
                // and be done for this update.
                unloadQueue.addFirst(next);
                break;
            }

            long actualQueuedTime = toBeUnloaded.remove(chunkPos);
            if (actualQueuedTime != queuedTime) {
                // The chunk has either been un-queued or re-queued.
                if (actualQueuedTime != 0) {
                    // If it was re-queued, put it back in the map.
                    toBeUnloaded.put(chunkPos, actualQueuedTime);
                }
                // Either way, skip it for now and go to the next entry.
                continue;
            }

            // This chunk is due for unloading
            unload(ChunkPos.getPackedX(chunkPos), ChunkPos.getPackedZ(chunkPos));

            if (countSinceLastThrottleCheck++ > 10) {
                countSinceLastThrottleCheck = 0;
                if (!shouldKeepTicking.getAsBoolean()) {
                    break;
                }
            }
        }

        if (saver.isBehind()) {
            saver.work(shouldKeepTicking);
        }

        LoadingJob loadingJob;
        while ((loadingJob = finishedJobs.peek()) != null) {
            if (!loadingJob.cancelled && loadingJob.result != null) {
                boolean complete;
                while (!(complete = loadingJob.result.step()) && shouldKeepTicking.getAsBoolean());
                if (!complete) {
                    return; // continue with it in the next frame
                }
                load(loadingJob.result.chunk);
            }

            finishedJobs.remove();
            if (!loadingJob.cancelled) {
                loadingJobs.remove(ChunkPos.toLong(loadingJob.x, loadingJob.z));
            }

            if (!shouldKeepTicking.getAsBoolean()) {
                return;
            }
        }

        saver.work(shouldKeepTicking);
    }

    /** Whether a chunk this far away has a simple underground. */
    private static boolean isBeyond(int distance, int dx, int dz) {
        return BobbertConfig.simpleUndergroundDistance > 0 && Math.max(Math.abs(dx), Math.abs(dz)) > distance;
    }

    private void updateUnderground(int newCenterX, int newCenterZ, List<LoadingJob> newJobs) {
        int near = BobbertConfig.simpleUndergroundDistance, far = near + SIMPLIFY_MARGIN;
        boolean changed = near != simpleUndergroundDistance;
        simpleUndergroundDistance = near;
        if (near <= 0) {
            if (!changed) return;
            near = far = viewDistance;
        }
        // What comes closer has to be complete
        for (int x = newCenterX - near; x <= newCenterX + near; x++) {
            for (int z = newCenterZ - near; z <= newCenterZ + near; z++) {
                LoadingJob job = loadingJobs.get(ChunkPos.toLong(x, z));
                if (job != null) {
                    if (!job.simpleUnderground) continue;
                    job.cancelled = true;
                } else {
                    Chunk chunk = getChunk(x, z);
                    if (chunk == null || Underground.getHidden(chunk) == 0) continue;
                }
                LoadingJob complete = new LoadingJob(x, z, false);
                loadingJobs.put(ChunkPos.toLong(x, z), complete);
                newJobs.add(complete);
            }
        }
        if (viewDistance < 0) return;
        int reach = changed ? viewDistance : far;
        for (int x = centerX - reach; x <= centerX + reach; x++) {
            for (int z = centerZ - reach; z <= centerZ + reach; z++) {
                if (!isBeyond(far, x - newCenterX, z - newCenterZ)) continue;
                Chunk chunk = getChunk(x, z);
                // Has to be saved as it was
                if (chunk == null || saver.getUnsaved(ChunkPos.toLong(x, z)) != null) continue;
                loadExecutor.execute(() -> {
                    int hidden = Underground.findHidden(chunk);
                    if (hidden != 0) toSimplify.add(new ImmutablePair<>(chunk, hidden));
                });
            }
        }
    }

    /** The mesh stays as it is: it shows more than is left, but nobody can see that. */
    private void simplifyFar() {
        Pair<Chunk, Integer> entry;
        while ((entry = toSimplify.poll()) != null) {
            Chunk chunk = entry.getLeft();
            int x = chunk.xPosition, z = chunk.zPosition;
            if (getChunk(x, z) == chunk
                && isBeyond(BobbertConfig.simpleUndergroundDistance, x - centerX, z - centerZ)) {
                Underground.hide(chunk, entry.getRight());
            }
        }
    }

    private @Nullable Pair<NBTTagCompound, FakeChunkStorage> loadTag(int x, int z) {
        NBTTagCompound tag;
        try {
            tag = storage.loadTag(x, z);
            if (tag != null) {
                return new ImmutablePair<>(tag, storage);
            }
            if (fallbackStorage != null) {
                tag = fallbackStorage.loadTag(x, z);
                if (tag != null) {
                    return new ImmutablePair<>(tag, fallbackStorage);
                }
            }
        } catch (IOException e) {
            Bobbert.LOG.warn("Could not read cached chunk {}, {}", x, z, e);
        }
        return null;
    }

    private void load(Chunk chunk) {
        Chunk simple = getChunk(chunk.xPosition, chunk.zPosition);
        fromDisk.add(ChunkPos.toLong(chunk.xPosition, chunk.zPosition));
        show(chunk);
        if (simple != null) {
            redrawSections(chunk.xPosition << 4, chunk.zPosition << 4, Underground.getHidden(simple));
            return;
        }
        // Angelica draws a chunk once its neighbours are there, so usually nothing next to this one is drawn yet
        if (!LoadedMods.ANGELICA || ChunkTrackerHolderWrapper.drawsWithoutNeighbours()) {
            redraw(chunk.xPosition, chunk.zPosition);
        }
    }

    private void unload(int x, int z) {
        cancelLoad(x, z);
        Chunk chunk = fakeChunks.remove(ChunkPos.toLong(x, z));
        fromDisk.remove(ChunkPos.toLong(x, z));
        // For the world the chunk is long gone, so only the renderer has to be told.
        if (chunk != null && LoadedMods.ANGELICA) {
            ChunkTrackerHolderWrapper.get(world)
                .onChunkStatusRemoved(x, z, ChunkStatus.FLAG_ALL);
        }
    }

    private void cancelLoad(int x, int z) {
        LoadingJob loadingJob = loadingJobs.remove(ChunkPos.toLong(x, z));
        if (loadingJob != null) {
            loadingJob.cancelled = true;
        }
    }

    private static String getCurrentWorldOrServerName() {
        IntegratedServer integratedServer = client.getIntegratedServer();
        if (integratedServer != null) {
            return integratedServer.getFolderName();
        }

        ServerData serverInfo = client.func_147104_D();
        if (serverInfo != null) {
            return serverInfo.serverIP.replace(':', '_');
        }

        return "unknown";
    }

    public static @Nullable FakeChunkManager getCurrent() {
        return current;
    }

    public int countShown() {
        return fakeChunks.size();
    }

    public int countLoading() {
        return loadingJobs.size();
    }

    public int countUnsaved() {
        return saver.countUnsaved();
    }

    /** Where the chunks of this server or world are, of all dimensions. */
    public File getCacheFolder() {
        return cacheFolder;
    }

    /** In bytes. */
    public long getCacheSize() {
        if (!cacheFolder.exists()) return 0;
        long size = 0;
        // FileUtils.sizeOfDirectory finds nothing in a folder that was only just created
        for (File file : FileUtils.listFiles(cacheFolder, null, true)) {
            size += file.length();
        }
        return size;
    }

    public String getDebugString() {
        return "F: " + fakeChunks.size() + " L: " + loadingJobs.size() + " U: " + toBeUnloaded.size();
    }

    private class LoadingJob implements Runnable {

        private final int x;
        private final int z;
        private final boolean simpleUnderground;
        private volatile boolean cancelled;
        private volatile @Nullable PendingChunk result;

        public LoadingJob(int x, int z, boolean simpleUnderground) {
            this.x = x;
            this.z = z;
            this.simpleUnderground = simpleUnderground;
        }

        @Override
        public void run() {
            if (cancelled) {
                return;
            }
            try {
                Pair<NBTTagCompound, FakeChunkStorage> tag = loadTag(x, z);
                if (tag != null) {
                    result = tag.getRight()
                        .deserialize(x, z, tag.getLeft(), world, simpleUnderground);
                }
            } catch (Exception | LinkageError e) {
                Bobbert.LOG.warn("Could not load cached chunk {}, {}", x, z, e);
            }
            finishedJobs.add(this);
        }
    }
}
