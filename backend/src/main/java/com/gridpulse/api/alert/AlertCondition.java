package com.gridpulse.api.alert;

/** What went wrong. An asset has at most one active alert per condition. */
public enum AlertCondition {
    /** Load above the warning or critical threshold. */
    OVERLOAD,
    /** Temperature above the warning or critical threshold. */
    OVERHEAT,
    /** No voltage: the asset is de-energized or not reporting. */
    OUTAGE
}
