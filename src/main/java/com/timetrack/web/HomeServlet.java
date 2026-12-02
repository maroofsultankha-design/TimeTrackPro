package com.timetrack.web;

import com.timetrack.model.User;
import java.io.IOException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

/** The start address ("/" and "/app"): sends everybody to their own dashboard. */
@WebServlet(urlPatterns = {"/app", "/app/", "/home"})
public class HomeServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = BaseServlet.currentUser(req);
        resp.sendRedirect(req.getContextPath() + (user == null ? "/login" : homeFor(user)));
    }

    /** First page of each role. */
    static String homeFor(User user) {
        return user.isAdmin() ? "/app/admin/users" : "/app/user/log";
    }
}
