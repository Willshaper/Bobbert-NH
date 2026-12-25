package com.wahfl2.bobbert.client;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentTranslation;

import com.wahfl2.bobbert.chunk.FakeChunkManager;

/** Tells how much is cached, on the client only. */
public class InfoCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "bobbert";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/bobbert";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        FakeChunkManager manager = FakeChunkManager.getCurrent();
        if (manager == null) {
            sender.addChatMessage(new ChatComponentTranslation("bobbert.info.off"));
            return;
        }
        sender.addChatMessage(
            new ChatComponentTranslation(
                "bobbert.info.chunks",
                manager.countShown(),
                manager.countLoading(),
                manager.countUnsaved()));
        sender.addChatMessage(
            new ChatComponentTranslation(
                "bobbert.info.cache",
                String.format("%.1f", manager.getCacheSize() / 1048576.0),
                manager.getCacheFolder()
                    .getPath()));
    }
}
