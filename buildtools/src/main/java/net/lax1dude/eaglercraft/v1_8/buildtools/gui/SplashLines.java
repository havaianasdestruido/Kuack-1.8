package net.lax1dude.eaglercraft.v1_8.buildtools.gui;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Creates a last-input resource overlay without changing the source checkout. */
public final class SplashLines {
	private static final String SPLASH_PATH = "assets/minecraft/texts/splashes.txt";
	private static final Pattern LINE = Pattern.compile("(?m)^[0-9]+ lines of code!(?=\\r?$)");

	private SplashLines() {
	}

	public static File createOverlay(File repository, File temporaryDirectory, long count) throws IOException {
		File source = new File(repository, "sources/resources/" + SPLASH_PATH);
		String original = new String(Files.readAllBytes(source.toPath()), StandardCharsets.UTF_8);
		Matcher matcher = LINE.matcher(original);
		if(!matcher.find()) throw new IOException("Missing lines-of-code splash in " + source);
		if(matcher.find()) throw new IOException("Expected exactly one lines-of-code splash in " + source);
		String updated = matcher.replaceFirst(Long.toString(count) + " lines of code!");
		File overlay = new File(temporaryDirectory, "splash-overlay");
		File target = new File(overlay, SPLASH_PATH);
		Files.createDirectories(target.getParentFile().toPath());
		Files.write(target.toPath(), updated.getBytes(StandardCharsets.UTF_8));
		System.out.println("Game source: " + count + " lines of code!");
		return overlay;
	}
}
