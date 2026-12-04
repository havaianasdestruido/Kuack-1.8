package net.lax1dude.eaglercraft.v1_8.buildtools.gui;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/** Counts physical lines without decoding source files or allocating per-line objects. */
final class GameSourceLines {
	private final byte[] buffer = new byte[16384];
	private long total;
	private boolean previousCR;
	private boolean unterminated;

	void startFile() {
		previousCR = false;
		unterminated = false;
	}

	void accept(byte[] bytes, int length) {
		for(int i = 0; i < length; ++i) {
			int b = bytes[i] & 255;
			if(b == '\r') {
				++total;
				previousCR = true;
				unterminated = false;
			}else if(b == '\n') {
				if(!previousCR) ++total;
				previousCR = false;
				unterminated = false;
			}else {
				previousCR = false;
				unterminated = true;
			}
		}
	}

	void endFile() {
		if(unterminated) ++total;
	}

	void countFile(File file) throws IOException {
		startFile();
		try(InputStream in = new FileInputStream(file)) {
			int length;
			while((length = in.read(buffer)) != -1) accept(buffer, length);
		}
		endFile();
	}

	long getTotal() {
		return total;
	}
}
