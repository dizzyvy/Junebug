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
            "super-mario-world.sfc",
            "file:///Junebug-UI-Reference/Super-Mario-World.sfc",
            "Super Mario World",
            "snes",
            "Nintendo",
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
            "the-legend-of-zelda-a-link-to-the-past.sfc",
            "file:///Junebug-UI-Reference/Legend-of-Zelda.sfc",
            "The Legend of Zelda: A Link to the Past",
            "snes",
            "Nintendo",
            now,
            now - 60_000,
            cover_two,
        ),
    )
