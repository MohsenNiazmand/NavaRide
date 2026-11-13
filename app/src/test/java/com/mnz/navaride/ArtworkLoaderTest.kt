package com.mnz.navaride

import com.mnz.navaride.media.artwork.ArtworkLoader
import org.junit.Assert.assertEquals
import org.junit.Test

class ArtworkLoaderTest {
    @Test fun smallImageIsNotDownsampled() = assertEquals(1, ArtworkLoader.calculateSampleSize(200, 200, 256))
    @Test fun largeImageIsDownsampledToPowerOfTwo() = assertEquals(8, ArtworkLoader.calculateSampleSize(3000, 3000, 256))
    @Test fun invalidSizeFallsBackToOne() = assertEquals(1, ArtworkLoader.calculateSampleSize(0, 0, 256))
}
