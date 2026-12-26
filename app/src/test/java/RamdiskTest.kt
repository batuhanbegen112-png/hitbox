import com.androidvirtualmaster.engine.Ramdisk
import org.junit.Test
import java.io.File

class RamdiskTest {
    @Test fun patchRealRamdisk() {
        val src = File("../ramdisk.img")
        if (src.exists()) Ramdisk.patch(src, File("../rd.img"))
    }
}
