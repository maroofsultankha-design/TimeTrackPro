package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.model.TimeLog;
import com.timetrack.model.User;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Downloads the filtered logs as a CSV file for Excel. Users can only export their own logs. */
@WebServlet(urlPatterns = {"/app/export.csv"})
public class ExportServlet extends HttpServlet {
    private static final Logger LOG = Logger.getLogger(ExportServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = BaseServlet.currentUser(req);
        Filters flt = Filters.parse(req, 30, user.isAdmin());
        Integer userId = user.isAdmin() ? flt.userId : Integer.valueOf(user.getId());   // never trust a user id from a normal user
        try {
            List<TimeLog> logs = BaseServlet.app(req).logs().search(userId, flt.from, flt.to, flt.task);
            resp.setContentType("text/csv;charset=UTF-8");
            resp.setHeader("Content-Disposition", "attachment; filename=\"time-report.csv\"");
            resp.getWriter().write('﻿');                 // byte-order mark so Excel reads UTF-8 correctly
            BaseServlet.app(req).reports().exportCsv(logs, resp.getWriter());
        } catch (DatabaseException e) {
            LOG.log(Level.SEVERE, "CSV export failed", e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database problem");
        }
    }
}
