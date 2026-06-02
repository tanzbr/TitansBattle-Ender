package me.roinujnosde.titansbattle.commands;

import co.aikar.commands.annotation.CommandPermission;
import co.aikar.commands.annotation.Subcommand;
import me.roinujnosde.titansbattle.BaseGame;
import me.roinujnosde.titansbattle.games.FreeForAllGame;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForceCommandsContractTest {

    @Test
    void forceStartCommandUsesConfiguredAliasAndStartPermission() throws NoSuchMethodException {
        Method method = TBCommands.class.getDeclaredMethod("forceStart", org.bukkit.command.CommandSender.class);

        assertEquals("%forcestart|force-start", method.getAnnotation(Subcommand.class).value());
        assertEquals("titansbattle.start", method.getAnnotation(CommandPermission.class).value());
    }

    @Test
    void forceDeathmatchCommandUsesConfiguredAliasAndDeathmatchPermission() throws NoSuchMethodException {
        Method method = TBCommands.class.getDeclaredMethod("forceDeathmatch", org.bukkit.command.CommandSender.class);

        assertEquals("%forcedeathmatch|force-deathmatch", method.getAnnotation(Subcommand.class).value());
        assertEquals("titansbattle.deathmatch", method.getAnnotation(CommandPermission.class).value());
    }

    @Test
    void forceControlMethodsArePublicBooleanApis() throws NoSuchMethodException {
        Method forceStart = BaseGame.class.getDeclaredMethod("forceStartBattle");
        Method isDeathmatchStarted = FreeForAllGame.class.getDeclaredMethod("isDeathmatchStarted");
        Method forceDeathmatch = FreeForAllGame.class.getDeclaredMethod("forceDeathmatch");

        assertTrue(Modifier.isPublic(forceStart.getModifiers()));
        assertEquals(boolean.class, forceStart.getReturnType());
        assertTrue(Modifier.isPublic(isDeathmatchStarted.getModifiers()));
        assertEquals(boolean.class, isDeathmatchStarted.getReturnType());
        assertTrue(Modifier.isPublic(forceDeathmatch.getModifiers()));
        assertEquals(boolean.class, forceDeathmatch.getReturnType());
    }
}
