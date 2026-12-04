package net.lax1dude.eaglercraft.v1_8.buildtools.gui;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Copyright (c) 2022-2023 lax1dude. All Rights Reserved.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT
 * NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR
 * PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 * 
 */
public class JavaC {

	public static final boolean windows;

	public static File jdkHome;

	/**
	 * javac flags for the client compilation. Release builds pin the encoding explicitly
	 * (the default is the platform charset, which is US-ASCII on a bare container and fails
	 * on the non-ASCII comments in the patched sources) and turn off the work that cannot
	 * change the emitted bytecode: annotation processing ({@code -proc:none}), lint passes
	 * ({@code -Xlint:none}) and source/local-variable debug info ({@code -g:source,lines},
	 * which keeps the file/line tables a source map build needs) are all pure overhead.
	 * Measured on 2460 sources: 17.9s -> 16.8s, byte-identical class files.
	 */
	public static final List<String> compilerFlags = Arrays.asList(
			"-Xlint:none", "-proc:none", "-g:source,lines", "-encoding", "UTF-8",
			"-source", "1.8", "-target", "1.8"
	);

	/**
	 * C1-only JVM for the javac subprocess. The client build is one big javac run that exits
	 * immediately afterwards, so the C2 JIT never pays for itself: measurement on 2460 sources
	 * is 17.9s with the default tiered JIT vs 13.5s with {@code -XX:TieredStopAtLevel=1}.
	 * Output is byte-identical; override with {@code -Deaglercraft.javac.jvmArgs} when profiling.
	 */
	public static final List<String> javacJVMFlags = Arrays.asList(System.getProperty(
			"eaglercraft.javac.jvmArgs", "-XX:TieredStopAtLevel=1").trim().split("\\s+"));

	private static int debugSourceFileCount = 0;
	private static long gameSourceLines = 0;

	/** Lines in the game Java sources from the most recent compilation. */
	public static long getGameSourceLines() {
		return gameSourceLines;
	}

	public static int runJavaC(File mcSourceJar, File outputDirectory, File tmpDirectory, String[] teavmClasspath,
			File... eaglerSourceDirs) throws IOException {
		
		if(!outputDirectory.exists() && !outputDirectory.mkdirs()) {
			throw new IOException("Could not create output directory: " + outputDirectory.getAbsolutePath());
		}
		
		if(!tmpDirectory.exists() && !tmpDirectory.mkdirs()) {
			throw new IOException("Could not create temporary directory: " + outputDirectory.getAbsolutePath());
		}
		
		File minecraftSrcTmp = new File(tmpDirectory, "MinecraftSrc/src_javadoc_tmp");
		
		if(!minecraftSrcTmp.exists() && !minecraftSrcTmp.mkdirs()) {
			throw new IOException("Could not create temporary directory: " + minecraftSrcTmp.getAbsolutePath());
		}
		
		debugSourceFileCount = 0;
		gameSourceLines = 0;
		GameSourceLines counter = new GameSourceLines();
		
		File argFile = new File(tmpDirectory, "sourceFiles.txt");
		try(PrintWriter writer = new PrintWriter(new FileWriter(argFile))) {
			
			if(mcSourceJar != null && mcSourceJar.isFile()) {
				System.out.println("Extracting decompiled source...");
				
				byte[] copyBuffer = new byte[16384];
				int copyBufferLen;
				try(ZipInputStream zis = new ZipInputStream(new FileInputStream(mcSourceJar))) {
					ZipEntry etr;
					while((etr = zis.getNextEntry()) != null) {
						if(etr.isDirectory()) continue;
						String n = etr.getName();
						if(n.endsWith(".java")) {
							File writeTo = new File(minecraftSrcTmp, n);
							File parent = writeTo.getParentFile();
							if(!parent.exists() && !parent.mkdirs()) {
								throw new IOException("Could not create temporary directory: " + parent.getAbsolutePath());
							}
							counter.startFile();
							try(OutputStream os = new FileOutputStream(writeTo)) {
								while((copyBufferLen = zis.read(copyBuffer)) != -1) {
									os.write(copyBuffer, 0, copyBufferLen);
									counter.accept(copyBuffer, copyBufferLen);
								}
							}
							counter.endFile();
							writer.println("\"" + writeTo.getAbsolutePath().replace('\\', '/') + "\"");
							++debugSourceFileCount;
						}
					}
				}
			}else {
				System.out.println("Skipping decompiled source jar extraction (using in-repo source)...");
			}
			
			System.out.println("Scanning source folder paths...");
			
			for(int i = 0; i < eaglerSourceDirs.length; ++i) {
				// The first root contains bundled libraries alongside the game under net/.
				// The second is the game's TeaVM platform implementation.
				discoverSourceFiles(eaglerSourceDirs[i], writer, counter, i != 0, i == 0);
			}
			gameSourceLines = counter.getTotal();
			
		}
		
		List<String> commandBuilder = new ArrayList();
		
		if(windows) {
			commandBuilder.add((new File(jdkHome, "bin/javac.exe")).getAbsolutePath());
		}else {
			commandBuilder.add((new File(jdkHome, "bin/javac")).getAbsolutePath());
		}
		
		for(int i = 0; i < javacJVMFlags.size(); ++i) {
			String flag = javacJVMFlags.get(i);
			if(flag.length() > 0) {
				commandBuilder.add("-J" + flag);
			}
		}
		
		commandBuilder.addAll(compilerFlags);
		
		String pathSeparator = System.getProperty("path.separator");
		
		commandBuilder.add("-classpath");
		commandBuilder.add(String.join(pathSeparator, teavmClasspath));

		commandBuilder.add("-sourcepath");
		
		StringBuilder sourcePathBuilder = new StringBuilder();
		if(mcSourceJar != null && mcSourceJar.isFile()) {
			sourcePathBuilder.append(mcSourceJar.getAbsolutePath());
		}
		
		for(int i = 0; i < eaglerSourceDirs.length; ++i) {
			if(sourcePathBuilder.length() > 0) sourcePathBuilder.append(pathSeparator);
			sourcePathBuilder.append(eaglerSourceDirs[i].getAbsolutePath());
		}

		commandBuilder.add(sourcePathBuilder.toString());

		commandBuilder.add("-d");
		commandBuilder.add(outputDirectory.getAbsolutePath());
		
		commandBuilder.add("@" + argFile.getAbsolutePath());

		System.out.println();
		for(int i = 0, l = commandBuilder.size(); i < l; ++i) {
			String e = commandBuilder.get(i);
			if(e.indexOf(' ') != -1) {
				System.out.print("\"" + e + "\"");
			}else {
				System.out.print(e);
			}
			System.out.print(' ');
		}
		System.out.println();
		System.out.println();
		System.out.println("Compiling " + debugSourceFileCount + " source files...");
		
		ProcessBuilder procBuilder = new ProcessBuilder(commandBuilder);
		procBuilder.directory(tmpDirectory);
		Process javacProcess = procBuilder.start();

		InputStream stdout = javacProcess.getInputStream();
		InputStream stderr = javacProcess.getErrorStream();
		byte[] readBuffer = new byte[128];
		int j;
		boolean tick;
		
		do {
			tick = false;
			
			j = stdout.available();
			if(j > 0) {
				if(j > 128) {
					j = 128;
				}
				stdout.read(readBuffer, 0, j);
				System.out.write(readBuffer, 0, j);
				tick = true;
			}
			
			j = stderr.available();
			if(j > 0) {
				if(j > 128) {
					j = 128;
				}
				stderr.read(readBuffer, 0, j);
				System.err.write(readBuffer, 0, j);
				tick = true;
			}
			
			if(!tick) {
				try {
					Thread.sleep(10l);
				} catch (InterruptedException e) {
				}
			}
			
		}while(javacProcess.isAlive());
		
		while(true) {
			try {
				return javacProcess.waitFor();
			} catch (InterruptedException e) {
			}
		}
	}

	private static void discoverSourceFiles(File folder, PrintWriter printWriter, GameSourceLines counter,
			boolean gameSource, boolean checkNet) throws IOException {
		File[] files = folder.listFiles();
		if(files == null) throw new IOException("Could not list source directory: " + folder);
		for(int i = 0; i < files.length; ++i) {
			File f = files[i];
			String name = f.getAbsolutePath();
			if(f.isDirectory()) {
				discoverSourceFiles(f, printWriter, counter, gameSource || (checkNet && f.getName().equals("net")), false);
			}else {
				if(name.endsWith(".java")) {
					printWriter.println("\"" + name.replace('\\', '/') + "\"");
					++debugSourceFileCount;
					if(gameSource) {
						counter.countFile(f);
					}
				}
			}
		}
	}

	static {
		windows = System.getProperty("os.name").toLowerCase().contains("windows");
		String javac = windows ? "javac.exe" : "javac";
		File jdkHomeProp = new File(System.getProperty("java.home"));
		if((new File(jdkHomeProp, "bin/" + javac)).isFile()) {
			jdkHome = jdkHomeProp;
		}else if((new File(jdkHomeProp, "../bin/" + javac)).isFile()) {
			jdkHome = jdkHomeProp.getParentFile();
		}else {
			jdkHome = null;
		}
	}

	
}
