#!/usr/bin/env python3
"""Add deterministic, disposable games to the debug emulator's Room database."""

import sqlite3
import sys
import time

database_path = sys.argv[1]
cover_one = sys.argv[2]
cover_two = sys.argv[3]
now = int(time.time() * 1000)

with sqlite3.connect(database_path) as database:
    database.execute(
        """
        INSERT INTO games (
            fileName, fileUri, title, systemId, developer, coverFrontUrl,
            lastIndexedAt, lastPlayedAt, isFavorite, customName, customCoverUri
        ) VALUES (?, ?, ?, ?, ?, NULL, ?, ?, 0, NULL, ?)
        """,
        (
            "pokemon-black-version-2.nds",
            "file:///Junebug-UI-Reference/Pokemon-Black-Version-2.nds",
            "Black Version 2",
            "nds",
            None,
            now,
            now,
            cover_one,
        ),
    )
    database.execute(
        """
        INSERT INTO games (
            fileName, fileUri, title, systemId, developer, coverFrontUrl,
            lastIndexedAt, lastPlayedAt, isFavorite, customName, customCoverUri
        ) VALUES (?, ?, ?, ?, ?, NULL, ?, ?, 0, NULL, ?)
        """,
        (
            "pokemon-heartgold.nds",
            "file:///Junebug-UI-Reference/Pokemon-HeartGold.nds",
            "HeartGold",
            "nds",
            None,
            now,
            now - 60_000,
            cover_two,
        ),
    )
