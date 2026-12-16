package com.junebug.emulator.lib.game

import android.os.Build
import android.os.Process
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Returns the preferred device ABI for the bitness of this running app process. */
fun currentProcessAbi(): String? =
    if (Process.is64Bit()) {
        Build.SUPPORTED_64_BIT_ABIS.firstOrNull()
    } else {
        Build.SUPPORTED_32_BIT_ABIS.firstOrNull()
    }

/** Checks a native library's ELF class and machine against the current app process ABI. */
fun File.isElfForCurrentProcess(): Boolean {
    val abi = currentProcessAbi() ?: return false
    val expectedHeader =
        when (abi) {
            "arm64-v8a" -> 2 to 183
            "armeabi-v7a" -> 1 to 40
            "x86" -> 1 to 3
            "x86_64" -> 2 to 62
            else -> return false
        }

    return try {
        RandomAccessFile(this, "r").use { file ->
            val is64Bit = expectedHeader.first == 2
            val headerSize = if (is64Bit) 64 else 52
            if (file.length() < headerSize) return false

            val header = ByteArray(headerSize)
            file.readFully(header)
            if (header[0] != 0x7f.toByte() ||
                header[1] != 'E'.code.toByte() ||
                header[2] != 'L'.code.toByte() ||
                header[3] != 'F'.code.toByte() ||
                header[4].toInt() != expectedHeader.first
            ) {
                return false
            }

            if (header[5].toInt() != 1) return false
            val byteOrder = ByteOrder.LITTLE_ENDIAN
            val elfHeader = ByteBuffer.wrap(header).order(byteOrder)
            if (elfHeader.get(6).toInt() != 1 || elfHeader.getShort(16).toInt() != 3 ||
                elfHeader.getShort(18).toInt() != expectedHeader.second
            ) {
                return false
            }

            val programOffset =
                if (is64Bit) {
                    elfHeader.getLong(32)
                } else {
                    elfHeader.getInt(28).toLong() and 0xffffffffL
                }
            val declaredHeaderSize = elfHeader.getShort(if (is64Bit) 52 else 40).toInt() and 0xffff
            val programEntrySize = elfHeader.getShort(if (is64Bit) 54 else 42).toInt() and 0xffff
            val programCount = elfHeader.getShort(if (is64Bit) 56 else 44).toInt() and 0xffff
            val minimumProgramEntrySize = if (is64Bit) 56 else 32
            if (programOffset < 0 ||
                declaredHeaderSize < headerSize ||
                programEntrySize < minimumProgramEntrySize ||
                programCount == 0 ||
                programOffset > file.length() ||
                programCount.toLong() > (file.length() - programOffset) / programEntrySize
            ) {
                return false
            }

            var hasLoadableSegment = false
            repeat(programCount) { index ->
                file.seek(programOffset + index * programEntrySize)
                val programHeader = ByteArray(minimumProgramEntrySize)
                file.readFully(programHeader)
                val entry = ByteBuffer.wrap(programHeader).order(byteOrder)
                val type = entry.getInt(0)
                val segmentOffset =
                    if (is64Bit) {
                        entry.getLong(8)
                    } else {
                        entry.getInt(4).toLong() and 0xffffffffL
                    }
                val segmentSize =
                    if (is64Bit) {
                        entry.getLong(32)
                    } else {
                        entry.getInt(16).toLong() and 0xffffffffL
                    }
                val memorySize =
                    if (is64Bit) {
                        entry.getLong(40)
                    } else {
                        entry.getInt(20).toLong() and 0xffffffffL
                    }
                if (segmentOffset < 0 || segmentSize < 0 || segmentSize > file.length() - segmentOffset) {
                    return false
                }
                if (type == 1) {
                    if (memorySize < segmentSize) return false
                    hasLoadableSegment = true
                }
            }
            hasLoadableSegment
        }
    } catch (_: Exception) {
        false
    }
}
