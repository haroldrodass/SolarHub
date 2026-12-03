package dev.eychro.solarHub.util;

public final class Permissions {

    private Permissions() {
    }

    // Comandos
    public static final String COMMAND_USE = "solarhub.command.use";
    public static final String COMMAND_RELOAD = "solarhub.command.reload";
    public static final String COMMAND_SETSPAWN = "solarhub.command.setspawn";
    public static final String COMMAND_SPAWN = "solarhub.command.spawn";
    public static final String COMMAND_HUB = "solarhub.command.hub";
    public static final String COMMAND_SOCIAL = "solarhub.command.social";
    public static final String COMMAND_FLY = "solarhub.command.fly";
    public static final String COMMAND_FLY_OTHERS = "solarhub.command.fly.others";
    public static final String COMMAND_BUILD = "solarhub.command.build";
    public static final String COMMAND_BUILD_OTHERS = "solarhub.command.build.others";

    // Bypass (Staff / Mods / Builders)
    public static final String BYPASS_BUILD = "solarhub.bypass.build";
    public static final String BYPASS_CHAT = "solarhub.bypass.chat";
    public static final String BYPASS_DROP = "solarhub.bypass.drop";
    public static final String BYPASS_PICKUP = "solarhub.bypass.pickup";
    public static final String BYPASS_DAMAGE = "solarhub.bypass.damage";
    public static final String BYPASS_MAINTENANCE = "solarhub.bypass.maintenance";
    public static final String BYPASS_COMMANDS = "solarhub.bypass.commands";

    // Moderación
    public static final String COMMAND_MODERATION = "solarhub.command.moderation";

    // Módulos y funciones
    public static final String VISIBILITY_STAFF = "solarhub.visibility.staff";
    public static final String DOUBLE_JUMP_USE = "solarhub.doublejump.use";
    public static final String LAUNCHPAD_USE = "solarhub.launchpad.use";
    public static final String HUB_PEARL_USE = "solarhub.pearl.use";
    public static final String JOIN_SILENT = "solarhub.join.silent";
    public static final String JOIN_FIREWORK = "solarhub.join.firework";
    public static final String SCOREBOARD_VIEW = "solarhub.scoreboard.view";
    public static final String TABLIST_VIEW = "solarhub.tablist.view";
    public static final String GADGET_GRAPPLE = "solarhub.gadget.grapple";
    public static final String GADGET_SPEED = "solarhub.gadget.speed";
    public static final String GADGET_ELYTRA = "solarhub.gadget.elytra";
    public static final String PET_RIDE = "solarhub.cosmetics.pets.ride";
    public static final String PET_RENAME = "solarhub.cosmetics.pets.rename";
}
