package ivorius.psychedelicraft.client;

import net.minecraft.util.StatCollector;

/** Durations for tooltips and recipe pages. */
public final class TimeText
{
    private TimeText() {}

    /** Ticks as seconds, minutes or hours. */
    public static String duration(int ticks)
    {
        int seconds = ticks / 20;
        if (seconds < 60)
            return StatCollector.translateToLocalFormatted("psychedelicraft.duration.seconds", seconds);
        int minutes = seconds / 60;
        if (minutes < 60)
            return StatCollector.translateToLocalFormatted("psychedelicraft.duration.minutes", minutes);
        return minutes % 60 == 0
                ? StatCollector.translateToLocalFormatted("psychedelicraft.duration.hours", minutes / 60)
                : StatCollector.translateToLocalFormatted("psychedelicraft.duration.hoursMinutes", minutes / 60, minutes % 60);
    }
}
