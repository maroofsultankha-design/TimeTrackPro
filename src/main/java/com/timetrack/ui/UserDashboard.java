package com.timetrack.ui;

import com.timetrack.AppContext;
import com.timetrack.model.User;

/** Regular user: log hours, view own logs, track productivity and generate personal reports. */
public class UserDashboard extends BaseDashboard {
    public UserDashboard(AppContext ctx, User user) {
        super(ctx, user, "My Time");
        addTab("Log time", new LogTimePanel(ctx, user));
        addTab("My logs", new MyLogsPanel(ctx, user));
        addTab("Productivity", new ProductivityPanel(ctx, user));
        addTab("My report", new PersonalReportPanel(ctx, user));
        selectTab(0);
    }
}
