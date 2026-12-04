"""
Offline tag clustering for QuizWeb (larpannihilator).

Reads the catalog that TagCollector built (games, tags, game_tags in data/la.db),
groups the tags into clusters, and writes the results back into the same database:

    clusters      (cluster_id, label, size)
    cluster_tags  (cluster_id, tag_id, strength)
    game_clusters (app_id, cluster_id, score)

Run from the project root, after the collector has finished:
    python tools/clustering/cluster_tags.py
    python tools/clustering/cluster_tags.py path/to/other.db   (optional)

Do not run it while TagCollector is saving (SQLite allows one writer at a time).
"""

import math
import sqlite3
import sys
from collections import defaultdict

import networkx as nx

# ---------------------------------------------------------------------------
# Settings (change these and re-run; the script rebuilds its tables every time)
# ---------------------------------------------------------------------------
DB_PATH = sys.argv[1] if len(sys.argv) > 1 else "data/la.db"

MIN_TAG_GAMES = 10     # a tag must be on at least this many games to take part
MIN_PAIR_GAMES = 3     # two tags must share at least this many games to be linked
NPMI_THRESHOLD = 0.10  # weaker links than this are ignored
TOP_K = 10             # each tag keeps at most its K strongest links
RESOLUTION = 2.0       # Louvain: higher = more, smaller clusters
SEED = 42              # makes Louvain give the same result on every run

# Stand-in for the tags.role column until the lookup table is filled in.
# Filters, quality, business, content, player-mode, hardware and software tags.
NOT_FOR_CLUSTERING = {
    "Singleplayer", "Indie", "Co-op", "Online Co-Op", "Local Co-Op", "Co-op Campaign",
    "Multiplayer", "Massively Multiplayer", "Local Multiplayer", "Split Screen",
    "4 Player Local", "Asynchronous Multiplayer", "PvP", "PvE",
    "Masterpiece", "Classic", "Cult Classic", "Beautiful", "Great Soundtrack",
    "Replay Value", "Addictive",
    "Free to Play", "Early Access",
    "Gore", "Violent", "Nudity", "Sexual Content", "Hentai", "Mature",
    "Controller", "VR", "TrackIR", "Mouse only", "Touch-Friendly", "Voice Control",
    "Asymmetric VR",
    "Software", "Utilities", "Design & Illustration", "Animation & Modeling",
    "Photo Editing", "Game Development", "Audio Production", "Software Training",
    "Hardware", "Benchmark", "Soundtrack", "Mod",
    "Remake", "Sequel", "Reboot", "NSFW", "Blood", "3D Vision"
}


def load_game_tags(conn):
    """Return {app_id: {tag_id: weight}} with weight = votes / the game's top votes."""

    #goes through game_tags table and and creates a dictionary to find votes of a tag based on app_id+tag_id
    rows = conn.execute("SELECT app_id, tag_id, votes FROM game_tags").fetchall()
    votes_by_game = defaultdict(dict)
    for app_id, tag_id, votes in rows:
        votes_by_game[app_id][tag_id] = votes or 0

    #creates the desired list of weights based on app_id and padding with top-voted tag against other tags
    weights = {}
    for app_id, tag_votes in votes_by_game.items():
        top = max(tag_votes.values())
        if top > 0:
            weights[app_id] = {t: v / top for t, v in tag_votes.items()}
    return weights


def choose_candidate_tags(conn, weights):
    """Tags that may be clustered: role says so (or not excluded), and common enough."""
    names = {}
    roles = {}

    #collecting all the names, tags, and roles
    for tag_id, name, role in conn.execute("SELECT tag_id, name, role FROM tags"):
        names[tag_id] = name
        roles[tag_id] = role

    #increments amt of times a certain tag is found in a game by combing through weights list
    games_per_tag = defaultdict(int)
    for tag_weights in weights.values():
        for tag_id in tag_weights:
            games_per_tag[tag_id] += 1

    #creates a set of tags that can be clustered
    candidates = set()
    for tag_id, name in names.items():
        if roles[tag_id] is not None:
            allowed = roles[tag_id] == "cluster"
        else:
            allowed = name not in NOT_FOR_CLUSTERING
        if allowed and games_per_tag[tag_id] >= MIN_TAG_GAMES:
            candidates.add(tag_id)
    return candidates, names


def npmi_scores(weights, candidates):
    """Weighted NPMI for every pair of candidate tags that share enough games."""
    n_games = len(weights)
    tag_total = defaultdict(float)    # sum of a tag's weights over all games
    pair_total = defaultdict(float)   # sum of min(weight_a, weight_b) over shared games
    pair_count = defaultdict(int)     # number of games that have both tags

    #finds the tags and weights of a current game in loop that are allowed to cluster, then pairs them and adds that recorded pair in the dicts
    for tag_weights in weights.values():
        tags = sorted(t for t in tag_weights if t in candidates)
        for t in tags:
            tag_total[t] += tag_weights[t]
        for i in range(len(tags)):
            for j in range(i + 1, len(tags)):
                a, b = tags[i], tags[j]
                pair_total[(a, b)] += min(tag_weights[a], tag_weights[b])
                pair_count[(a, b)] += 1

    scores = {}
    for (a, b), together in pair_total.items():
        if pair_count[(a, b)] < MIN_PAIR_GAMES:
            continue
        #joint probability of ab
        p_ab = together / n_games
        #mutual probabilities of a and b appearing
        p_a = tag_total[a] / n_games
        p_b = tag_total[b] / n_games
        if p_ab <= 0 or p_ab >= 1:
            continue
        #how often we see the two tags together / how much we predicted they would be together because of how common they were
        pmi = math.log(p_ab / (p_a * p_b))
        scores[(a, b)] = pmi / -math.log(p_ab)   # NPMI, between -1 and 1
    return scores


def build_graph(scores, candidates):
    """Keep each tag's TOP_K strongest links above the threshold."""
    neighbours = defaultdict(list)
    for (a, b), s in scores.items():
        if s >= NPMI_THRESHOLD:
            neighbours[a].append((s, b))
            neighbours[b].append((s, a))

    graph = nx.Graph()
    graph.add_nodes_from(candidates)
    for tag, links in neighbours.items():
        for s, other in sorted(links, reverse=True)[:TOP_K]:
            graph.add_edge(tag, other, weight=s)
    graph.remove_nodes_from([t for t in list(graph.nodes) if graph.degree(t) == 0])
    return graph


def save_results(conn, graph, communities, names, weights):
    """Rebuild clusters, cluster_tags and game_clusters from scratch."""
    conn.executescript("""
        DROP TABLE IF EXISTS game_clusters;
        DROP TABLE IF EXISTS cluster_tags;
        DROP TABLE IF EXISTS clusters;
        CREATE TABLE clusters (
            cluster_id INTEGER PRIMARY KEY,
            label      TEXT NOT NULL,
            size       INTEGER NOT NULL
        );
        CREATE TABLE cluster_tags (
            cluster_id INTEGER REFERENCES clusters,
            tag_id     INTEGER REFERENCES tags,
            strength   REAL,
            PRIMARY KEY (cluster_id, tag_id)
        );
        CREATE TABLE game_clusters (
            app_id     INTEGER REFERENCES games,
            cluster_id INTEGER REFERENCES clusters,
            score      REAL,
            PRIMARY KEY (app_id, cluster_id)
        );
    """)

    cluster_of = {}
    for cluster_id, members in enumerate(communities, start=1):
        # strength = how tied a tag is to the rest of its own cluster
        strength = {t: sum(graph[t][o]["weight"] for o in graph[t] if o in members)
                    for t in members}
        ranked = sorted(members, key=lambda t: strength[t], reverse=True)
        label = " / ".join(names[t] for t in ranked[:3])   # temporary name; rename by hand

        conn.execute("INSERT INTO clusters VALUES (?, ?, ?)", (cluster_id, label, len(members)))
        for t in ranked:
            conn.execute("INSERT INTO cluster_tags VALUES (?, ?, ?)",
                         (cluster_id, t, strength[t]))
            cluster_of[t] = cluster_id

    # Each game's profile: its tag weight per cluster, as a share of its clustered weight
    for app_id, tag_weights in weights.items():
        per_cluster = defaultdict(float)
        for t, w in tag_weights.items():
            if t in cluster_of:
                per_cluster[cluster_of[t]] += w
        total = sum(per_cluster.values())
        for cluster_id, w in per_cluster.items():
            conn.execute("INSERT INTO game_clusters VALUES (?, ?, ?)",
                         (app_id, cluster_id, w / total))


def main():
    conn = sqlite3.connect(DB_PATH)
    try:
        weights = load_game_tags(conn)
        candidates, names = choose_candidate_tags(conn, weights)
        scores = npmi_scores(weights, candidates)
        graph = build_graph(scores, candidates)
        communities = nx.community.louvain_communities(
            graph, weight="weight", resolution=RESOLUTION, seed=SEED)
        communities = sorted(communities, key=len, reverse=True)

        with conn:   # one transaction: all tables are replaced, or nothing changes
            save_results(conn, graph, communities, names, weights)

        print(f"games: {len(weights)}, candidate tags: {len(candidates)}, "
              f"tags in graph: {graph.number_of_nodes()}, links: {graph.number_of_edges()}, "
              f"clusters: {len(communities)}")
        for cluster_id, label, size in conn.execute(
                "SELECT cluster_id, label, size FROM clusters ORDER BY cluster_id"):
            print(f"  {cluster_id:>3}  ({size:>2} tags)  {label}")
    finally:
        conn.close()


if __name__ == "__main__":
    main()
