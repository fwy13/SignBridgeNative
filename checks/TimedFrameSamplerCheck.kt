import com.fwy13.signbridge.camera.TimedFrameSampler

fun main() {
    fun frame(value: Float) = FloatArray(126) { value }
    val sampler = TimedFrameSampler()
    for (index in 0..4) sampler.append(frame(1f), index * 200L)
    check(sampler.snapshot() == null) { "Must wait for real startup observations" }
    sampler.append(frame(1f), 1000)
    val first = checkNotNull(sampler.snapshot())
    check(first.size == 60 && first.all { row -> row.size == 126 && row.all { it == 1f } })
    first[0][0] = 999f
    check(sampler.snapshot()!![0][0] == 1f) { "Snapshots must be independent" }
    check(!sampler.append(frame(9f), 1000).first) { "Reject duplicate timestamps" }
    // Simulate a slow camera changing from one letter to another.
    for (index in 6..16) sampler.append(frame(2f), index * 200L)
    check(sampler.spanMs <= 2000)
    check(sampler.snapshot()!!.all { row -> row.all { it == 2f } }) { "Old sign must expire" }
    check(!sampler.append(frame(2f), 3711).second) { "A delayed camera frame must not discard a valid window" }
    check(sampler.snapshot() != null && sampler.spanMs <= 2000)
    // check(sampler.append(frame(3f), 4000).second) { "Long gaps must restart capture" }
    check(sampler.append(frame(3f), 6000).second) { "Gaps beyond the window must restart capture" }
    check(sampler.snapshot() == null)
    sampler.reset()
    check(sampler.count == 0 && sampler.spanMs == 0L && sampler.snapshot() == null)
    check(runCatching { sampler.append(FloatArray(125), 5000) }.isFailure)
    check(runCatching { sampler.append(frame(Float.NaN), 5000) }.isFailure)
    println("TimedFrameSampler checks passed")
}
