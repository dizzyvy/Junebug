#!/usr/bin/env python3
"""Seed deterministic generic games in the disposable debug emulator database."""

import sqlite3
import sys

database_path, cover_one, cover_two = sys.argv[1:]
indexed_at = 1_760_000_000_000

fixtures = (
    ("fixture-one.nds", "Game One", cover_one, indexed_at, indexed_at),
    ("fixture-two.nds", "Game Two", cover_two, indexed_at, indexed_at - 60_000),
)

with sqlite3.connect(database_path) as database:
    database.executemany(
        """
        INSERT INTO games (
            fileName, fileUri, title, systemId, developer, coverFrontUrl,
            lastIndexedAt, lastPlayedAt, isFavorite, customName, customCoverUri
        ) VALUES (?, ?, ?, 'nds', NULL, NULL, ?, ?, 0, NULL, ?)
        """,
        (
            (file_name, f"file:///Junebug-UI-Reference/{file_name}", title,
             indexed, played, cover_uri)
            for file_name, title, cover_uri, indexed, played in fixtures
        ),
    )
