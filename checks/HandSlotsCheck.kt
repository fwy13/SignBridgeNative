import com.fwy13.signbridge.camera.HandDetection
import com.fwy13.signbridge.camera.HandPoint
import com.fwy13.signbridge.camera.HandTracker
import com.fwy13.signbridge.models.HandPreprocessor

fun main() {
    val points = List(21) { i -> HandPoint(.2f + i * .01f, .3f + i * .02f, i * .001f) }
    for ((label, expectedOffset) in listOf("Left" to 63, "Right" to 0)) {
        val raw = HandTracker().encode(listOf(HandDetection(label, 1f, points)), 1000)
        val input = HandPreprocessor.prepare(raw, swapHandedness = true, mirrorX = false)
        val absentOffset = 63 - expectedOffset
        check((absentOffset until absentOffset + 63).all { input[it] == 0f })
        check(input[expectedOffset] == 0f && input[expectedOffset + 1] == 0f)
        check(input[expectedOffset + 3] != 0f)
        check(input[expectedOffset + 5] == points[1].z) { "Keep depth unchanged" }
    }
    val both = HandTracker().encode(listOf(
        HandDetection("Left", 1f, points), HandDetection("Right", .9f, points)
    ), 1000)
    val input = HandPreprocessor.prepare(both, swapHandedness = true, mirrorX = false)
    check(input.sliceArray(0..62).contentEquals(input.sliceArray(63..125)))
    println("Hand slot checks passed: MP Left -> last slot, MP Right -> first slot")
}
