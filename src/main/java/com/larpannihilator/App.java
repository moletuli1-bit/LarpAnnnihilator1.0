package com.larpannihilator;
import com.larpannihilator.server.ServiceDispatcher;
import io.github.cdimascio.dotenv.Dotenv;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.rendering.template.JavalinThymeleaf;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.util.Map;

public class App{
    public static void main(String[] args){
        //loading the environment variables
        Dotenv dotenv = Dotenv.load();
        //serviceDispatcher var
        var sd = new ServiceDispatcher();

        //creating the "kitchen"/server with configuration settings for when localhost calls it
        var app = Javalin.create(config -> {
            //adding routes/menu options for the localhost to order
            config.routes.get("/", sd::ShowAccount);
            config.routes.get("/quiz", sd::ShowQuiz);
            config.routes.get("/results", sd::ShowResults);
            config.routes.get("/path", sd::ShowPath);
            config.routes.get("/login/steam", sd::ShowSteamLogin);
            config.routes.post("/login/steam", sd::HandleSteamLogin);

            //adding static files to config to use css+images+js
            config.staticFiles.add(staticFiles -> {
                staticFiles.directory = "/public";
                staticFiles.location = Location.CLASSPATH;
            });

            //Using Thymeleaf
            config.fileRenderer(new JavalinThymeleaf(createTemplateEngine()));
        }).start(Integer.parseInt(dotenv.get("PORT", "7070")));
    }

    //Thymeleaf configuration settings to shorten name requests and let Thymeleaf to know where to look
    //returns the configured settings in a TemplateEngine variable
    private static TemplateEngine createTemplateEngine() {
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCacheable(false);

        var engine = new TemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}