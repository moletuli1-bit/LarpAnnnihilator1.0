package com.quizweb;
import io.github.cdimascio.dotenv.Dotenv;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.rendering.template.JavalinThymeleaf;
import java.util.Map;

public class App{
    public static void main(String[] args){
        //loading the environment variables
        Dotenv dotenv = Dotenv.load();

        //creating the "kitchen"/server with configuration settings for when localhost calls it
        var app = Javalin.create(config -> {
            //adding routes/menu options for the localhost to order
            config.routes.get("/", ctx -> ctx.render("templates/account.html", Map.of()));
            config.routes.get("/quiz", ctx -> ctx.render("templates/quiz.html", Map.of()));
            config.routes.get("/results", ctx -> ctx.render("templates/results.html", Map.of()));
            config.routes.get("/path", ctx -> ctx.render("templates/path.html", Map.of()));

            //adding static files to config to use css+images+js
            config.staticFiles.add(staticFiles -> {
                staticFiles.directory = "/public";
                staticFiles.location = Location.CLASSPATH;
            });

            //Using Thymeleaf
            config.fileRenderer(new JavalinThymeleaf());
        }).start(Integer.parseInt(dotenv.get("PORT", "7070")));
    }
}