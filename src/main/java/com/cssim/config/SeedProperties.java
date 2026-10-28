package com.cssim.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings for the first-run demo data (see application.properties). */
@ConfigurationProperties(prefix = "cssim.seed")
public class SeedProperties {

    private boolean enabled = true;

    private String adminUsername = "admin";

    private String adminEmail = "admin@cssim.local";

    /** No built-in default: set CSSIM_ADMIN_PASSWORD, or a random one is made on first run. */
    private String adminPassword = "";

    private String studentUsername = "student";

    private String studentEmail = "student@cssim.local";

    private String studentPassword = "Student123!";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getAdminUsername() {
        return adminUsername;
    }

    public void setAdminUsername(String adminUsername) {
        this.adminUsername = adminUsername;
    }

    public String getAdminEmail() {
        return adminEmail;
    }

    public void setAdminEmail(String adminEmail) {
        this.adminEmail = adminEmail;
    }

    public String getAdminPassword() {
        return adminPassword;
    }

    public void setAdminPassword(String adminPassword) {
        this.adminPassword = adminPassword;
    }

    public String getStudentUsername() {
        return studentUsername;
    }

    public void setStudentUsername(String studentUsername) {
        this.studentUsername = studentUsername;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public String getStudentPassword() {
        return studentPassword;
    }

    public void setStudentPassword(String studentPassword) {
        this.studentPassword = studentPassword;
    }
}
