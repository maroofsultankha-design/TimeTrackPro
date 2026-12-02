package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.model.User;

/** Admin: user management, time-log management, reports and system configuration. */
public class AdminDashboard extends BaseDashboard {
    public AdminDashboard(AppContext ctx, User admin) {
        super(ctx, admin, "Admin Console");
        addTab("Users", new UserManagementPanel(ctx, admin));
        addTab("Time logs", new AdminLogsPanel(ctx));
        addTab("Reports", new AdminReportPanel(ctx));
        addTab("Settings", new SettingsPanel(ctx));
        selectTab(0);
    }
}
