package com.cssim.model;

/**
 * Drives how the frontend renders the scenario's evidence panel.
 * The scoring logic is identical for every type: pick one option, it is right or wrong.
 */
public enum ScenarioType {
    PHISHING_EMAIL,
    URL_INSPECTION,
    LOG_ANALYSIS,
    POLICY_DECISION,
    MULTIPLE_CHOICE
}
