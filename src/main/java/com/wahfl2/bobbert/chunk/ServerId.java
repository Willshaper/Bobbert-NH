package com.wahfl2.bobbert.chunk;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import javax.annotation.Nullable;

import org.apache.commons.io.FileUtils;

import com.wahfl2.bobbert.Bobbert;

/**
 * Tells apart the servers of a network, which all have the same address. ServerUtilities sends the id of its world to
 * every player who joins.
 */
public class ServerId {

    /** The original mod has the hash of the world seed here, which 1.7.10 servers do not send. */
    static final String DEFAULT_FOLDER = "123456";
    private static final String FILE = "server-id.txt";

    private static volatile @Nullable UUID current;

    /** Can be called on any thread. */
    public static void set(@Nullable UUID id) {
        current = id;
    }

    static @Nullable UUID get() {
        return current;
    }

    /** The first server that is seen at an address gets the default folder, with all that is in there already. */
    static String getFolder(File cacheFolder, @Nullable UUID id) {
        if (id == null) return DEFAULT_FOLDER;
        File owner = new File(cacheFolder, DEFAULT_FOLDER + "/" + FILE);
        try {
            if (!owner.exists()) {
                FileUtils.writeStringToFile(owner, id.toString(), StandardCharsets.UTF_8.name());
                return DEFAULT_FOLDER;
            }
            String ownerId = FileUtils.readFileToString(owner, StandardCharsets.UTF_8.name())
                .trim();
            return ownerId.equals(id.toString()) ? DEFAULT_FOLDER : id.toString();
        } catch (IOException e) {
            Bobbert.LOG.warn("Could not read or write {}", owner, e);
            return DEFAULT_FOLDER;
        }
    }
}
