package com.larpannihilator;
import com.larpannihilator.contracts.IGameCatalog;
import com.larpannihilator.contracts.IQuestionBank;
import com.larpannihilator.dataaccess.Database;
import com.larpannihilator.dataaccess.GameCatalogDAO;
import com.larpannihilator.dataaccess.QuestionDAO;
import com.larpannihilator.dataaccess.SteamHandler;
import com.larpannihilator.server.GenreAnalyzer;
import com.larpannihilator.server.PathFinder;
import com.larpannihilator.server.Recommender;
import com.larpannihilator.server.ServiceDispatcher;
import io.github.cdimascio.dotenv.Dotenv;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.rendering.template.JavalinThymeleaf;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.IOException;
import java.sql.SQLException;

public class App{
    public static void main(String[] args) throws SQLException, IOException {
        //loading the environment variables
        Dotenv dotenv = Dotenv.load();

        //Initialize db
        Database db = new Database(dotenv.get("DB_PATH", "data/la.db"));
        db.initialize();

        //serviceDispatcher var with a passed game catalog data (right now we pass the GameCatalogDAO) and steam handler
        IGameCatalog gCatalog = new GameCatalogDAO(db);
        SteamHandler sHandler = new SteamHandler();
        GenreAnalyzer gAnalyzer = new GenreAnalyzer();
        Recommender recommender = new Recommender();
        IQuestionBank questionBank = new QuestionDAO();
        PathFinder pathFinder = new PathFinder();
        var sd = new ServiceDispatcher(gCatalog, sHandler, gAnalyzer, recommender, questionBank, pathFinder);

        //creating the "kitchen"/server with configuration settings for when localhost calls it
        var app = Javalin.create(config -> {
            //adding routes/menu options for the localhost to order
            config.routes.get("/", sd::showAccount);
            config.routes.get("/quiz", sd::showQuiz);
            config.routes.get("/results", sd::showResults);
            config.routes.get("/path", sd::showPath);
            config.routes.get("/login/steam", sd::ShowSteamLogin);
            config.routes.post("/login/steam", sd::HandleSteamLogin);
            config.routes.post("/quiz", sd::handleQuiz);

            //adding static files to config to use CSS+images+js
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