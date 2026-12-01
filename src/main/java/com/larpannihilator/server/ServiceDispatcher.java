package com.larpannihilator.server;
import io.javalin.http.Context;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import java.util.Map;

public class ServiceDispatcher {
    //Goal/Job: receive every request made by the browser/localhost and handle them in here.
    //          Communicate back to browser

    //All the routes/pages/menu items on the website
    public void ShowAccount(Context ctx) {
        ctx.render("account", Map.of());
    }
    public void ShowQuiz(Context ctx) {
        ctx.render("quiz", Map.of());
    }
    public void ShowResults(Context ctx) {
        ctx.render("results", Map.of());
    }
    public void ShowPath(Context ctx) {
        ctx.render("path", Map.of());
    }
}
