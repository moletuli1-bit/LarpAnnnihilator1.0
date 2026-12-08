package com.larpannihilator.server;

import com.larpannihilator.dataaccess.Database;
import com.larpannihilator.dataaccess.GameCatalogDAO;
import com.larpannihilator.dataaccess.QuestionDAO;
import com.larpannihilator.model.GameProfile;
import com.larpannihilator.model.Question;
import com.larpannihilator.model.QuizOption;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

// Checks the hand-picked quiz games against the REAL catalog in la.db.
// Unlike GenreAnalyzerTest and RecommenderTest, this needs the database to be built;
// if it isn't, the catalog test is skipped instead of failing.
// Run it again after any catalog change (new collector run, clustering re-run).
class QuestionDAOTest {

    private List<Question> questions;
    private Map<Integer, GameProfile> profiles;

    @BeforeEach
    void setUp() {
        questions = new QuestionDAO().getQuestions();

        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        Database db = new Database(dotenv.get("DB_PATH", "data/la.db"));
        try {
            profiles = new GameCatalogDAO(db).getAllGameProfiles();
        } catch (RuntimeException e) {
            profiles = Map.of(); // tables missing: the catalog hasn't been built on this machine
        }
    }

    @Test
    void everyQuizGameIsInTheCatalog() {
        assumeFalse(profiles.isEmpty(),
                "Catalog is empty or missing: build la.db first (or check DB_PATH).");

        List<String> missing = new ArrayList<>();
        for (Question q : questions) {
            for (QuizOption opt : q.getOptions()) {
                if (!profiles.containsKey(opt.getValue())) {
                    missing.add(opt.getValue() + " " + opt.getLabel());
                }
            }
        }

        assertTrue(missing.isEmpty(), "Quiz games missing from the catalog: " + missing);
    }

    @Test
    void noQuizGameAppearsTwice() {
        Set<Integer> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        for (Question q : questions) {
            for (QuizOption opt : q.getOptions()) {
                if (!seen.add(opt.getValue())) {
                    duplicates.add(opt.getValue() + " " + opt.getLabel());
                }
            }
        }

        assertTrue(duplicates.isEmpty(), "Quiz games listed more than once: " + duplicates);
    }
}
