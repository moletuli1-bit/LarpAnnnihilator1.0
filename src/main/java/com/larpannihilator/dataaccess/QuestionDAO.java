package com.larpannihilator.dataaccess;

import com.larpannihilator.contracts.IQuestionBank;
import com.larpannihilator.model.Question;
import com.larpannihilator.model.QuizOption;

import java.util.ArrayList;
import java.util.List;

// Quiz questions are hand-picked and written here in code (not read from la.db),
// so every teammate gets the same quiz without filling a database table.
public class QuestionDAO implements IQuestionBank {
    private final List<Question> questions;

    public QuestionDAO() {
        questions = new ArrayList<>();

        addQuestion("Horror & Mystery: which of these have you enjoyed?",
                new QuizOption(381210, "Dead by Daylight"),
                new QuizOption(739630, "Phasmophobia"),
                new QuizOption(319510, "Five Nights at Freddy's"),
                new QuizOption(1966720, "Lethal Company"),
                new QuizOption(383870, "Firewatch"),
                new QuizOption(414700, "Outlast 2"),
                new QuizOption(57300, "Amnesia: The Dark Descent"),
                new QuizOption(282140, "SOMA"));

        addQuestion("Cozy & Wholesome: which of these have you enjoyed?",
                new QuizOption(413150, "Stardew Valley"),
                new QuizOption(1190970, "House Flipper 2"),
                new QuizOption(1135690, "Unpacking"),
                new QuizOption(1629520, "A Little to the Left"),
                new QuizOption(728880, "Overcooked! 2"),
                new QuizOption(1290000, "PowerWash Simulator"),
                new QuizOption(1419170, "My Singing Monsters"),
                new QuizOption(593150, "Ooblets"),
                new QuizOption(673950, "Farm Together"));

        addQuestion("Military & Grand Strategy: which of these have you enjoyed?",
                new QuizOption(552990, "World of Warships"),
                new QuizOption(394360, "Hearts of Iron IV"),
                new QuizOption(289070, "Sid Meier's Civilization VI"),
                new QuizOption(203770, "Crusader Kings II"),
                new QuizOption(779340, "Total War: THREE KINGDOMS"),
                new QuizOption(594570, "Total War: WARHAMMER II"),
                new QuizOption(529340, "Victoria 3"),
                new QuizOption(392110, "Endless Space 2"));

        addQuestion("Story & Visual Novels: which of these have you enjoyed?",
                new QuizOption(319630, "Life is Strange"),
                new QuizOption(1222140, "Detroit: Become Human"),
                new QuizOption(250320, "The Wolf Among Us"),
                new QuizOption(1989270, "Slay the Princess"),
                new QuizOption(914800, "Coffee Talk"),
                new QuizOption(1546920, "Overboard!"),
                new QuizOption(1398100, "Orwell's Animal Farm"));

        addQuestion("Platformers: which of these have you enjoyed?",
                new QuizOption(367520, "Hollow Knight"),
                new QuizOption(322170, "Geometry Dash"),
                new QuizOption(504230, "Celeste"),
                new QuizOption(40800, "Super Meat Boy"),
                new QuizOption(774361, "Blasphemous"),
                new QuizOption(250760, "Shovel Knight"),
                new QuizOption(531510, "Just Shapes & Beats"),
                new QuizOption(764790, "The Messenger"),
                new QuizOption(332200, "Axiom Verge"));

        addQuestion("Fantasy RPGs: which of these have you enjoyed?",
                new QuizOption(72850, "The Elder Scrolls V: Skyrim"),
                new QuizOption(1245620, "Elden Ring"),
                new QuizOption(435150, "Divinity: Original Sin 2"),
                new QuizOption(306130, "The Elder Scrolls Online"),
                new QuizOption(570940, "Dark Souls: Remastered"),
                new QuizOption(1184370, "Pathfinder: Wrath of the Righteous"),
                new QuizOption(1903340, "Clair Obscur: Expedition 33"),
                new QuizOption(1501750, "Lords of the Fallen"),
                new QuizOption(1845910, "Dragon Age: The Veilguard"));

        addQuestion("Building, Management & Survival: which of these have you enjoyed?",
                new QuizOption(105600, "Terraria"),
                new QuizOption(322330, "Don't Starve Together"),
                new QuizOption(252490, "Rust"),
                new QuizOption(251570, "7 Days to Die"),
                new QuizOption(294100, "RimWorld"),
                new QuizOption(427520, "Factorio"),
                new QuizOption(108600, "Project Zomboid"),
                new QuizOption(892970, "Valheim"),
                new QuizOption(255710, "Cities: Skylines"));

        addQuestion("Shooters & Competitive Multiplayer: which of these have you enjoyed?",
                new QuizOption(730, "Counter-Strike 2"),
                new QuizOption(440, "Team Fortress 2"),
                new QuizOption(570, "Dota 2"),
                new QuizOption(359550, "Tom Clancy's Rainbow Six Siege"),
                new QuizOption(550, "Left 4 Dead 2"),
                new QuizOption(578080, "PUBG: BATTLEGROUNDS"),
                new QuizOption(1172470, "Apex Legends"),
                new QuizOption(311210, "Call of Duty: Black Ops III"));

        addQuestion("Sci-fi & Space: which of these have you enjoyed?",
                new QuizOption(976730, "Halo: The Master Chief Collection"),
                new QuizOption(1222730, "STAR WARS: Squadrons"),
                new QuizOption(359320, "Elite Dangerous"),
                new QuizOption(337000, "Deus Ex: Mankind Divided"),
                new QuizOption(9900, "Star Trek Online"),
                new QuizOption(637090, "BATTLETECH"),
                new QuizOption(799600, "Cosmoteer"));

        addQuestion("Roguelikes & Survivors: which of these have you enjoyed?",
                new QuizOption(250900, "The Binding of Isaac: Rebirth"),
                new QuizOption(311690, "Enter the Gungeon"),
                new QuizOption(1942280, "Brotato"),
                new QuizOption(1794680, "Vampire Survivors"),
                new QuizOption(2321470, "Deep Rock Galactic: Survivor"),
                new QuizOption(259680, "Tales of Maj'Eyal"));

        addQuestion("Cards, Boards & Tactics: which of these have you enjoyed?",
                new QuizOption(646570, "Slay the Spire"),
                new QuizOption(2379780, "Balatro"),
                new QuizOption(470220, "UNO"),
                new QuizOption(1128810, "RISK: Global Domination"),
                new QuizOption(583950, "Artifact"),
                new QuizOption(320430, "Ascension: Deckbuilding Game"),
                new QuizOption(1131620, "Dominion"),
                new QuizOption(438140, "Star Realms"));

        addQuestion("Party Games: which of these have you enjoyed?",
                new QuizOption(945360, "Among Us"),
                new QuizOption(285900, "Gang Beasts"),
                new QuizOption(880940, "Pummel Party"),
                new QuizOption(386940, "Ultimate Chicken Horse"),
                new QuizOption(1483870, "Draw & Guess"),
                new QuizOption(506500, "Party Panic"),
                new QuizOption(1005300, "The Jackbox Party Pack 6"));

        addQuestion("Racing & Driving: which of these have you enjoyed?",
                new QuizOption(284160, "BeamNG.drive"),
                new QuizOption(2990, "FlatOut 2"),
                new QuizOption(675010, "MudRunner"),
                new QuizOption(690790, "DiRT Rally 2.0"),
                new QuizOption(805550, "Assetto Corsa Competizione"),
                new QuizOption(2290180, "Riders Republic"),
                new QuizOption(1205970, "MX vs ATV Legends"));

        addQuestion("Fighting Games: which of these have you enjoyed?",
                new QuizOption(976310, "Mortal Kombat 11"),
                new QuizOption(389730, "TEKKEN 7"),
                new QuizOption(1364780, "Street Fighter 6"),
                new QuizOption(678950, "DRAGON BALL FighterZ"),
                new QuizOption(627270, "Injustice 2"),
                new QuizOption(383980, "Rivals of Aether"));

        addQuestion("Hacking & Logic Puzzles: which of these have you enjoyed?",
                new QuizOption(365450, "Hacknet"),
                new QuizOption(716490, "EXAPUNKS"),
                new QuizOption(2060160, "The Farmer Was Replaced"),
                new QuizOption(454950, "Mainlining"));

        addQuestion("Retro Shooters: which of these have you enjoyed?",
                new QuizOption(519860, "DUSK"),
                new QuizOption(2280, "DOOM + DOOM II"),
                new QuizOption(2310, "Quake"),
                new QuizOption(2005010, "Warhammer 40,000: Boltgun"),
                new QuizOption(1000410, "WRATH: Aeon of Ruin"));
    }

    private void addQuestion(String text, QuizOption... options) {
        int id = questions.size() + 1;
        questions.add(new Question(id, text, List.of(options)));
    }

    @Override
    public List<Question> getQuestions() {
        return questions;
    }
}