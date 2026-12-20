package ua.kpi.comsys.dop;

/**
 * Незмінна ієрархія повідомлень (Data-Oriented Programming).
 */
public sealed interface Notification permits TextMsg, ImageMsg, AudioMsg {
}
