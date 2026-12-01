# Distant Horizons Integration Implementation Plan (Kuack-1.8)

## Overview
Mirroring the Sodium port pattern (commit `decfb4e2af2a9e046e51f0dbc80984076ab2aada`), this implementation integrates Distant Horizons (DH) baked-in LOD directly into the native renderer without bundling upstream binaries.

## Integration Points

### 1. ViewFrustum.java (LOD Slot Allocation & Coordinate Wrapping)
- **Expand chunk radius**: Modify `setCountChunksXYZ` to support DH distances (beyond `renderDistanceChunks * 2 + 1`)
- **LOD slot allocation**: Add `countChunksXLOD`, `countChunksZLOD` for distant slots
- **Coordinate wrapping**: Extend `func_178157_a` to handle LOD coordinate space
- **Position updates**: Modify `updateChunkPositions` to track LOD chunk positions
- **LOD chunk retrieval**: Add `getRenderChunkLOD(BlockPos pos, int lodLevel)` method

### 2. RenderGlobal.java (LOD Scheduling & Rendering)
- **LOD distance tracking**: Add `lodDistanceChunks[]` array for different LOD levels
- **Setup terrain extension**: Extend `setupTerrain` to schedule LOD chunks via `renderDispatcher`
- **LOD queue integration**: Add `chunksToUpdateLOD[]` sets for different LOD levels
- **Update chunks**: Modify `updateChunks` to process LOD tasks with distance-based sorting
- **Render block layer**: Extend `renderBlockLayer` to handle LOD mesh levels
- **Shadow LOD entities**: Update `renderShadowLODEntities` for DH shadow support

### 3. RenderChunk.java (LOD Mesh Generation)
- **LOD mesh types**: Add `rebuildChunkLOD(float x, float y, float z, ChunkCompileTaskGenerator generator, int lodLevel)`
- **Simplified meshes**: Generate lower-detail meshes for distant slots
- **LOD frame indices**: Extend shadow LOD frame tracking for general LOD
- **LOD compilation tasks**: Add `makeCompileTaskLOD(int lodLevel)` method
- **Transparency LOD**: Support LOD-specific transparency resort

### 4. ChunkUpdateManager.java (LOD Scheduling - Optional Extension)
- **LOD task types**: Extend `Type` enum or reuse existing with distance flags
- **Distance sorting**: Enhance `bestDistance` calculation for LOD levels
- **Queue management**: Separate queues or priority for LOD tasks

## Implementation Details

### ViewFrustum Changes
```java
// Add LOD distance tracking
protected int countChunksXLOD;
protected int countChunksZLOD;
protected RenderChunk[] renderChunksLOD;

// Extend setCountChunksXYZ
protected void setCountChunksXYZ(int renderDistanceChunks, int[] lodDistances) {
    int i = renderDistanceChunks * 2 + 1;
    this.countChunksX = i;
    this.countChunksY = 16;
    this.countChunksZ = i;
    
    // LOD levels
    for (int lod = 0; lod < lodDistances.length; lod++) {
        int lodI = lodDistances[lod] * 2 + 1;
        this.countChunksXLOD = lodI;
        this.countChunksZLOD = lodI;
        // Allocate LOD render chunks
        int lodSize = lodI * this.countChunksY * lodI;
        this.renderChunksLOD = new RenderChunk[lodSize];
    }
}
```

### RenderGlobal Changes
```java
// Add LOD tracking
private int[] lodDistanceChunks;
private Set<RenderChunk>[] chunksToUpdateLOD;

// Extend setupTerrain for LOD
public void setupTerrain(Entity viewEntity, double partialTicks, ICamera camera, int frameCount,
        boolean playerSpectator, int[] lodDistances) {
    // Existing near chunk logic...
    
    // Add LOD chunk scheduling
    for (int lod = 0; lod < lodDistances.length; lod++) {
        int lodDist = lodDistances[lod];
        // Schedule LOD chunks beyond normal render distance
        for (int j = -lodDist; j <= lodDist; ++j) {
            for (int k = -lodDist; k <= lodDist; ++k) {
                // Skip near chunks already handled
                if (Math.abs(j) <= this.renderDistanceChunks && Math.abs(k) <= this.renderDistanceChunks) {
                    continue;
                }
                RenderChunk renderchunk1 = this.viewFrustum.getRenderChunkLOD(
                    new BlockPos((j << 4) + 8, i, (k << 4) + 8), lod);
                // Schedule LOD task...
            }
        }
    }
}
```

### RenderChunk Changes
```java
// Add LOD mesh generation
public void rebuildChunkLOD(float x, float y, float z, ChunkCompileTaskGenerator generator, int lodLevel) {
    // Simplified mesh generation for LOD level
    // Reduce vertex count, simplify geometry based on lodLevel
    // Reuse existing rebuild logic with LOD-specific optimizations
}

// Add LOD compilation task
public ChunkCompileTaskGenerator makeCompileTaskLOD(int lodLevel) {
    this.finishCompileTask();
    this.compileTask = new ChunkCompileTaskGenerator(this, 
        ChunkCompileTaskGenerator.Type.REBUILD_CHUNK_LOD, lodLevel);
    return this.compileTask;
}
```

## Sodium Port Pattern Reference
- **Nearest-camera scheduling**: Distance-based sorting in `updateChunks` (lines 145-180 in ChunkUpdateManager)
- **Deduplication**: `queuedByChunk` map prevents duplicate tasks (lines 108-112)
- **Task limits**: Queue bounded to 100 tasks (lines 188-192)
- **Immediate updates**: `updateChunkNow` for near chunks (lines 220-228)

## Testing & Validation
1. Verify LOD distance calculations match DH specifications
2. Test performance impact with various LOD configurations
3. Validate coordinate wrapping for LOD slots
4. Ensure deduplication works across LOD levels
5. Confirm mesh simplification quality vs performance

## Completion Criteria
- [ ] ViewFrustum LOD slot allocation implemented
- [ ] RenderGlobal LOD scheduling integrated
- [ ] RenderChunk LOD mesh generation functional
- [ ] TODO.md updated to mark completion
- [ ] Performance benchmarks compared to Sodium port

## Files to Modify
1. `/home/user/Kuack-1.8/sources/main/java/net/minecraft/client/renderer/ViewFrustum.java`
2. `/home/user/Kuack-1.8/sources/main/java/net/minecraft/client/renderer/RenderGlobal.java`
3. `/home/user/Kuack-1.8/sources/main/java/net/minecraft/client/renderer/chunk/RenderChunk.java`
4. `/home/user/Kuack-1.8/sources/main/java/net/lax1dude/eaglercraft/v1_8/minecraft/ChunkUpdateManager.java` (optional)
5. `/home/user/Kuack-1.8/TODO.md` (completion update)
