package checks;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.fork.ForkUi;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/** The borrowed heroes' places on the hero screen: even pixels, in the middle, and nothing of the screen left empty. */
public class SplashTest extends Check {

	private static final int P = ForkUi.SPLASH_PIXEL;

	@BeforeClass
	public static void start() throws Exception {
		Headless.start();
	}

	private static BufferedImage read( String art ) throws Exception {
		return ImageIO.read(new File(art));
	}

	@Test
	public void everyPixelOfTheDrawingHasTheSameSize() throws Exception {
		for (HeroClass cls : HeroClass.values()){
			if (!cls.splashArt().startsWith("splashes/fork_")) continue;
			BufferedImage img = read(cls.splashArt());
			for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++)
				Assert.assertEquals(cls + " at " + x + "," + y, img.getRGB(x - x % P, y - y % P), img.getRGB(x, y));
		}
	}

	@Test
	public void theScreenShowsWholePixelsAndIsFull() throws Exception {
		int[][] screens = {{1080, 2340, 6}, {1080, 2400, 6}, {1440, 3200, 8}, {720, 1280, 4}, {2340, 1080, 6}, {1600, 720, 4}, {1600, 2560, 7}};
		for (HeroClass cls : HeroClass.values()){
			BufferedImage img = read(cls.splashArt());
			for (int[] s : screens){
				Camera.main = new Camera(0, 0, (int)Math.ceil(s[0] / (float)s[2]), (int)Math.ceil(s[1] / (float)s[2]), s[2]);
				Image splash = new Image();
				splash.width = img.getWidth();
				splash.height = img.getHeight();
				ForkUi.fitSplash(splash, cls.splashArt());

				String at = cls + " on " + s[0] + "x" + s[1];
				Assert.assertTrue(at + ": empty strip", splash.y <= 0.01f && splash.y + splash.height() >= Camera.main.height - 0.01f);
				Assert.assertEquals(at + ": not in the middle", Camera.main.width / 2f, splash.x + splash.width() / 2f, 0.01f);
				if (cls.splashArt().startsWith("splashes/fork_")){
					float pixel = splash.scale.y * P * s[2];
					Assert.assertEquals(at + ": uneven pixels", Math.round(pixel), pixel, 0.001f);
				}
			}
		}
	}
}
