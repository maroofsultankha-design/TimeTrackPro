package com.timetrack.web;

import com.timetrack.exception.DatabaseException;
import com.timetrack.exception.ValidationException;
import com.timetrack.model.Role;
import com.timetrack.model.User;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/** Admin: list accounts, create, edit and delete users. */
@WebServlet(urlPatterns = {"/app/admin/users"})
public class UsersServlet extends BaseServlet {
    private static final String PATH = "/app/admin/users";

    @Override protected boolean acceptsPost() { return true; }

    @Override
    protected void show(HttpServletRequest req, HttpServletResponse resp, User admin) throws IOException, DatabaseException {
        List<User> users = app(req).users().listUsers();
        int editId = intParam(req, "edit", 0);
        User editing = users.stream().filter(u -> u.getId() == editId).findFirst().orElse(null);
        String ctx = req.getContextPath();

        StringBuilder sb = new StringBuilder("<div class=\"split\"><div class=\"card grow\"><h2>User accounts</h2><div class=\"scroll\"><table><thead><tr>")
            .append("<th>ID</th><th>Name</th><th>E-mail</th><th>Role</th><th>Created</th><th></th></tr></thead><tbody>");
        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (User u : users) {
            sb.append("<tr><td>").append(u.getId()).append("</td><td>").append(Html.esc(u.getName()))
              .append("</td><td>").append(Html.esc(u.getEmail())).append("</td><td>").append(Html.esc(u.getRole()))
              .append("</td><td>").append(u.getCreatedAt() == null ? "" : u.getCreatedAt().format(f))
              .append("</td><td class=\"actions\"><a class=\"btn small\" href=\"").append(ctx).append(PATH).append("?edit=").append(u.getId()).append("\">Edit</a>");
            if (u.getId() != admin.getId()) {
                sb.append("<form method=\"post\" action=\"").append(ctx).append(PATH).append("\" data-confirm=\"Delete ")
                  .append(Html.esc(u.getName())).append(" and all of their time logs?\">").append(Page.csrf(req))
                  .append("<input type=\"hidden\" name=\"action\" value=\"delete\"><input type=\"hidden\" name=\"id\" value=\"").append(u.getId())
                  .append("\"><button class=\"btn small danger\">Delete</button></form>");
            }
            sb.append("</td></tr>");
        }
        sb.append("</tbody></table></div></div>");

        boolean edit = editing != null;
        sb.append("<div class=\"card side\"><h2>").append(edit ? "Edit account" : "New account").append("</h2>")
          .append("<form method=\"post\" action=\"").append(ctx).append(PATH).append(edit ? "?edit=" + editing.getId() : "").append("\">")
          .append(Page.csrf(req)).append("<input type=\"hidden\" name=\"action\" value=\"save\">")
          .append("<input type=\"hidden\" name=\"id\" value=\"").append(edit ? editing.getId() : "").append("\">")
          .append("<label>Name<input name=\"name\" maxlength=\"100\" required value=\"").append(Html.esc(Page.val(req, "name", edit ? editing.getName() : ""))).append("\"></label>")
          .append("<label>E-mail<input type=\"email\" name=\"email\" required value=\"").append(Html.esc(Page.val(req, "email", edit ? editing.getEmail() : ""))).append("\"></label>")
          .append("<label>Role<select name=\"role\">");
        String role = Page.val(req, "role", edit ? editing.getRole().name() : Role.USER.name());
        for (Role r : Role.values()) {
            sb.append("<option value=\"").append(r.name()).append('"').append(r.name().equals(role) ? " selected" : "").append('>').append(Html.esc(r)).append("</option>");
        }
        sb.append("</select></label><label>Password<input type=\"password\" name=\"password\" autocomplete=\"new-password\"")
          .append(edit ? "" : " required").append("></label>")
          .append(edit ? "<p class=\"muted small\">Leave the password empty to keep the current one.</p>" : "")
          .append("<div class=\"row\"><button class=\"btn primary\">").append(edit ? "Update user" : "Add user").append("</button>")
          .append(edit ? "<a class=\"btn\" href=\"" + ctx + PATH + "\">Cancel</a>" : "").append("</div></form></div></div>");
        Page.render(req, resp, "Users", PATH, sb.toString());
    }

    @Override
    protected String handle(HttpServletRequest req, User admin) throws ValidationException, DatabaseException {
        String action = param(req, "action");
        if ("delete".equals(action)) {
            return app(req).users().deleteUser(intParam(req, "id", -1), admin.getId());
        }
        Role role;
        try {
            role = Role.fromDb(param(req, "role"));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Please choose a role.");
        }
        String password = req.getParameter("password") == null ? "" : req.getParameter("password");
        int id = intParam(req, "id", 0);
        if (id == 0) return app(req).users().createUser(param(req, "name"), param(req, "email"), role, password);
        return app(req).users().updateUser(id, param(req, "name"), param(req, "email"), role, password);
    }

    @Override
    protected String redirectTarget(HttpServletRequest req) {
        return req.getContextPath() + PATH;      // after a save or delete go back to the clean list
    }
}
