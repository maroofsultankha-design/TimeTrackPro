package com.timetrack.web;

import com.timetrack.AppContext;
import com.timetrack.db.DBConnection;
import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

/** Creates the shared services when the web application starts and releases the database when it stops. */
@WebListener
public class AppContextListener implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext sc = event.getServletContext();
        if (sc.getAttribute(Keys.APP) == null) {          // tests may have put their own AppContext here
            sc.setAttribute(Keys.APP, AppContext.createDefault());
        }
        sc.log("TimeTrack Pro started");
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        DBConnection.closeAll();
        event.getServletContext().log("TimeTrack Pro stopped");
    }
}
