package net.lax1dude.eaglercraft.v1_8.buildtools.task.teavm;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.teavm.backend.javascript.JSModuleType;
import org.teavm.diagnostics.ProblemSeverity;
import org.teavm.tooling.TeaVMTargetType;
import org.teavm.tooling.builder.BuildException;
import org.teavm.tooling.builder.BuildResult;
import org.teavm.tooling.builder.BuildStrategy;
import org.teavm.tooling.builder.InProcessBuildStrategy;
import org.teavm.tooling.builder.RenderedProblem;
import org.teavm.vm.TeaVMOptimizationLevel;
import org.teavm.vm.TeaVMPhase;
import org.teavm.vm.TeaVMProgressFeedback;
import org.teavm.vm.TeaVMProgressListener;

/**
 * Copyright (c) 2022 LAX1DUDE. All Rights Reserved.
 * 
 * WITH THE EXCEPTION OF PATCH FILES, MINIFIED JAVASCRIPT, AND ALL FILES
 * NORMALLY FOUND IN AN UNMODIFIED MINECRAFT RESOURCE PACK, YOU ARE NOT ALLOWED
 * TO SHARE, DISTRIBUTE, OR REPURPOSE ANY FILE USED BY OR PRODUCED BY THE
 * SOFTWARE IN THIS REPOSITORY WITHOUT PRIOR PERMISSION FROM THE PROJECT AUTHOR.
 * 
 * NOT FOR COMMERCIAL OR MALICIOUS USE
 * 
 * (please read the 'LICENSE' file this repo's root directory for more info)
 * 
 */
public class TeaVMBridgeImpl {

	static {
		System.out.println("[TeaVMBridge] Class was loaded");
	}

	/**
	 * <h3>List of required options:</h3>
	 * <table>
	 * <tr><td><b>classPathEntries</b></td><td>-&gt; BuildStrategy.setClassPathEntries(List&lt;String&gt;)</td></tr>
	 * <tr><td><b>entryPointName</b></td><td>-&gt; BuildStrategy.setEntryPointName(String)</td></tr>
	 * <tr><td><b>mainClass</b></td><td>-&gt; BuildStrategy.setMainClass(String)</td></tr>
	 * <tr><td><b>minifying</b></td><td>-&gt; BuildStrategy.setMinifying(boolean)</td></tr>
	 * <tr><td><b>optimizationLevel</b></td><td>-&gt; BuildStrategy.setOptimizationLevel(TeaVMOptimizationLevel)</td></tr>
	 * <tr><td><b>generateSourceMaps</b></td><td>-&gt; BuildStrategy.setSourceMapsFileGenerated(boolean)</td></tr>
	 * <tr><td><b>targetDirectory</b></td><td>-&gt; BuildStrategy.setTargetDirectory(String)</td></tr>
	 * <tr><td><b>targetFileName</b></td><td>-&gt; BuildStrategy.setTargetFileName(String)</td></tr>
	 * <tr><td><b>assertionsRemoved</b></td><td>-&gt; BuildStrategy.setAssertionsRemoved(boolean) (optional, defaults to false)</td></tr>
	 * <tr><td><b>targetType</b></td><td>-&gt; BuildStrategy.setTargetType(TeaVMTargetType) (optional, defaults to JAVASCRIPT)</td></tr>
	 * <tr><td><b>jsModuleType</b></td><td>-&gt; BuildStrategy.setJsModuleType(JSModuleType) (optional, defaults to UMD, the 0.9.2 wrapper shape)</td></tr>
	 * <tr><td><b>asyncEnabled</b></td><td>-&gt; BuildStrategy.setAsyncEnabled(boolean) (optional, defaults to true; @Async was always on in 0.9.2)</td></tr>
	 * </table>
	 * <br>
	 */
	public static boolean compileTeaVM(Map<String, Object> options) throws RuntimeException {
		
		System.out.println();
		System.out.println("[TeaVMBridge] Configuring InProcessBuildStrategy:");
		
		for(Entry<String, Object> etr : options.entrySet()) {
			System.out.println("[TeaVMBridge]     " + etr.getKey() + " = " + etr.getValue());
		}
		
		System.out.println();
		
		BuildStrategy buildStrategy = new InProcessBuildStrategy();
		
		long start = System.currentTimeMillis();
		BuildResult result = null;
		
		buildStrategy.setClassPathEntries((List<String>)options.get("classPathEntries"));
		buildStrategy.setDebugInformationGenerated(false);
		buildStrategy.setEntryPointName((String)options.get("entryPointName"));
		buildStrategy.setMainClass((String)options.get("mainClass"));
		buildStrategy.setMaxTopLevelNames(16000); // TODO: what does this do? sounds important
		buildStrategy.setObfuscated(((Boolean)options.get("minifying")).booleanValue());
		buildStrategy.setOptimizationLevel(TeaVMOptimizationLevel.valueOf((String)options.get("optimizationLevel")));
		Object assertionsRemoved = options.get("assertionsRemoved");
		if(assertionsRemoved != null) {
			// drops java `assert` checks (and the AssertionError paths they pull in) from the
			// output; off by default because it removes runtime checks from the shipped client
			buildStrategy.setAssertionsRemoved(((Boolean)assertionsRemoved).booleanValue());
		}
		buildStrategy.setSourceFilesCopied(false);
		buildStrategy.setSourceMapsFileGenerated(((Boolean)options.get("generateSourceMaps")).booleanValue());
		buildStrategy.setTargetDirectory((String)options.get("targetDirectory"));
		buildStrategy.setTargetFileName((String)options.get("targetFileName"));
		Object targetType = options.get("targetType");
		buildStrategy.setTargetType(targetType != null ? TeaVMTargetType.valueOf((String)targetType) : TeaVMTargetType.JAVASCRIPT);
		Object jsModuleType = options.get("jsModuleType");
		buildStrategy.setJsModuleType(jsModuleType != null ? JSModuleType.valueOf((String)jsModuleType) : JSModuleType.UMD);
		Object asyncEnabled = options.get("asyncEnabled");
		buildStrategy.setAsyncEnabled(asyncEnabled == null || ((Boolean)asyncEnabled).booleanValue());
		
		buildStrategy.setProgressListener(new TeaVMProgressListener() {
			
			@Override
			public TeaVMProgressFeedback progressReached(int var1) {
				return TeaVMProgressFeedback.CONTINUE;
			}
			
			@Override
			public TeaVMProgressFeedback phaseStarted(TeaVMPhase var1, int var2) {
				if(var1 == TeaVMPhase.DEPENDENCY_ANALYSIS) {
					System.out.println("[TeaVMBridge] Analyzing dependencies...");
				}else if(var1 == TeaVMPhase.COMPILING) {
					System.out.println("[TeaVMBridge] Running compiler...");
				}
				return TeaVMProgressFeedback.CONTINUE;
			}
		});
		
		try {
			result = buildStrategy.build();
		}catch(BuildException ex) {
			throw new RuntimeException("[TeaVMBridge] BuildException thrown while building!", ex.getCause());
		}catch(Throwable t) {
			throw new RuntimeException("[TeaVMBridge] Unhandled exception thrown while building!", t);
		}

		System.out.println();
		System.out.println("[TeaVMBridge] Build complete! Took " + ((System.currentTimeMillis() - start) / 1000l) + " seconds");
		
		boolean returnError = false;
		// 0.17.1: BuildResult.getProblems() is List<RenderedProblem>, not ProblemProvider.
		// Only severity ERROR fails the build; WARNINGs are reported but do not fail it
		// (0.9.2 bridge treated every problem as an error).
		List<RenderedProblem> problems = result.getProblems();
		if(problems != null && problems.size() > 0) {
			int errors = 0;
			for(int i = 0, l = problems.size(); i < l; ++i) {
				if(problems.get(i).getSeverity() == ProblemSeverity.ERROR) {
					++errors;
				}
			}
			returnError = errors > 0;
			System.err.println("[TeaVMBridge] Encountered " + problems.size() + " problems while building (" + errors + " errors):");
			for(int i = 0, l = problems.size(); i < l; ++i) {
				RenderedProblem prob = problems.get(i);
				System.err.println("[TeaVMBridge]     - " + prob.getSeverity() + ": " + prob.getText());
				if(prob.getStackTrace() != null && prob.getStackTrace().length() > 0) {
					System.err.println(prob.getStackTrace());
				}
			}
			System.err.println();
		}
		
		return !returnError;
	}

}
