"""Guard the shared Tessellator lifecycle while building distant-horizon tiles.

Uploading a WorldRenderer directly does not finish its draw. The next tile pass
(or any other user of the singleton Tessellator) then throws "already building".
"""
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1] / 'sources/main/java'
LOD_RENDERER = ROOT / 'net/lax1dude/eaglercraft/v1_8/distanthorizons/LodRenderer.java'
TESSELLATOR = ROOT / 'net/minecraft/client/renderer/Tessellator.java'
WORLD_RENDERER = ROOT / 'net/lax1dude/eaglercraft/v1_8/opengl/WorldRenderer.java'


class LodRendererLifecycleTest(unittest.TestCase):
    def test_each_tile_list_finishes_its_batch_before_starting_another(self):
        source = LOD_RENDERER.read_text(encoding='utf-8')
        build_tile = source.split('private void buildTile(', 1)[1].split('private void putSkirtCell(', 1)[0]
        # Check the operations in all three passes, including the water and
        # wireframe passes that may be skipped by configuration. draw() must
        # run inside each list, even if a pass emits zero vertices.
        operations = re.findall(
            r'wr\.begin\([^;]*\)|EaglercraftGPU\.glNewList\([^;]*\)|'
            r'Tessellator\.getInstance\(\)\.draw\(\)|EaglercraftGPU\.glEndList\(\)',
            build_tile,
        )
        operations = [re.sub(r'\s+', '', op) for op in operations]
        self.assertEqual(operations, [
            'wr.begin(GL_QUADS,DefaultVertexFormats.POSITION_COLOR)',
            'EaglercraftGPU.glNewList(fillList,GL_COMPILE)',
            'Tessellator.getInstance().draw()',
            'EaglercraftGPU.glEndList()',
            'wr.begin(GL_QUADS,DefaultVertexFormats.POSITION_COLOR)',
            'EaglercraftGPU.glNewList(waterList,GL_COMPILE)',
            'Tessellator.getInstance().draw()',
            'EaglercraftGPU.glEndList()',
            'wr.begin(GL_LINES,DefaultVertexFormats.POSITION_COLOR)',
            'EaglercraftGPU.glNewList(wireList,GL_COMPILE)',
            'Tessellator.getInstance().draw()',
            'EaglercraftGPU.glEndList()',
        ])
        self.assertNotIn('func_181679_a(wr)', build_tile)

    def test_draw_releases_world_renderer_before_upload(self):
        tessellator = TESSELLATOR.read_text(encoding='utf-8')
        draw = tessellator.split('public void draw()', 1)[1].split('public WorldRenderer getWorldRenderer()', 1)[0]
        self.assertLess(draw.index('this.worldRenderer.finishDrawing();'),
                        draw.index('this.vboUploader.func_181679_a(this.worldRenderer);'))
        world_renderer = WORLD_RENDERER.read_text(encoding='utf-8')
        finish = world_renderer.split('public void finishDrawing()', 1)[1].split('public ByteBuffer getByteBuffer()', 1)[0]
        self.assertIn('this.isDrawing = false;', finish)


if __name__ == '__main__':
    unittest.main()
