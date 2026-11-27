# Theo dõi thay đổi nhận diện chữ cái — 27/11/2026

## Phân tích nguyên nhân trên 6 mẫu nhận diện sai

- Dữ liệu đối chiếu: `s.json`, `t.json`, `x.json`, `H.json`, `M.json`, `K.json` (pipeline `alphabet-camera-v3-timed`, model `handgcn_lite_dialect-bang-chu-cai_20261019_223626`, SHA-256 `d632ebd7...`, kích thước ảnh `480×640`).
- **Lệch tỉ lệ khung hình (nguyên nhân chính)**: Dữ liệu train (`VOYA-Collector`) thu ở `1280×720` (16:9 ngang) và Web Tester chạy ở `960×540` (16:9 ngang), trong khi `NativeCamera` trên máy chạy ở `480×640` (3:4 dọc). Chuẩn hóa `hands126_v1` chia theo `span` mà không quy đổi tỉ lệ khung hình, khiến trục `X` bị kéo giãn ~2,37 lần so với dữ liệu train (tương đương hệ số bù `aspectX = (480/640) / (16/9) = 0.421875`).
- **Trục `Z` không được chuẩn hóa (`hands126_v1`)**: `z` giữ nguyên đơn vị MediaPipe (`1 / imageWidth`). Với `imageWidth = 480` và tay gần camera, biên độ `z` lớn hơn dữ liệu train (ví dụ `M.json` có `z ∈ [-0.288, 0.000]` so với `[-0.046, 0.000]` ở fixture chuẩn), làm `M` bị kéo về `Q`/`N`.
- **Cửa sổ 2 giây và mép khung hình**: Mỗi cửa sổ 2 giây có 11–18 quan sát thật (~5,5–9 FPS); một số clip chứa frame chuyển tiếp hoặc cổ tay sát/ngoài mép phải (`x > 1.0` ở `s.json` clip 0, `H.json` clip 0, `K.json` clip 0).
- **Kiểm chứng phát lại trên model TFLite thật** (`handgcn_lite_dialect-bang-chu-cai_20261019_223626.tflite` qua `LiteRT` WASM): chỉ riêng bù `aspectX = 0.421875` đưa `s.json` clip 1 lên `S` (99,5%), `t.json` clips 1–3 lên `T` (94,5%–95,8%), `x.json` clips 0–1 lên `X` (96,9%–98,9%), `H.json` clip 1 lên `H` (98,9%); khi giảm thêm ảnh hưởng `z` (`z = 0`), `M.json` đạt `M` (99,0%) và `H.json` clip 0 đạt `H` (91,6%).

## Thay đổi đã thực hiện (Bước 1)

- `app/src/main/kotlin/com/fwy13/signbridge/models/HandPreprocessor.kt` — thêm tham số `aspectX: Float = 1f` vào `prepare()` và `prepareHandGcn()`, nhân `(x - wristX)` và `z` với `aspectX` trước khi tính `span` và chuẩn hóa.
- `app/src/main/kotlin/com/fwy13/signbridge/models/WordEngine.kt` — thêm `aspectX: Float = 1f` cho `predict()`, `prepare()` và `prepareLegacyWord()` (nhánh `"hands126_v1"` mà model HandGCN đang dùng). Giá trị mặc định `1f` giữ nguyên `word` mode và `debugAlphabetFixture`.
- `app/src/main/kotlin/com/fwy13/signbridge/models/AlphabetEngine.kt` — chuyển tiếp `aspectX: Float = 1f` trong `prepare()` và `predictRaw()`.
- `app/src/main/kotlin/com/fwy13/signbridge/camera/RecognitionSession.kt` — trong `submit()`, tính `aspectX = (current.width.toFloat() / current.height.toFloat()) / (16f / 9f)` khi `mode == "alphabet"` và truyền vào `engine.predictRaw(frames, aspectX)`. Giữ lời gọi cũ trong comment; dữ liệu skeleton và JSON chẩn đoán vẫn giữ tọa độ gốc.
- Giữ nguyên cửa sổ `2000 ms` của `TimedFrameSampler` để bảo toàn đủ 2 nhịp cho các chữ động (`Ă, Â, Đ, Ê, Ô, Ơ, Ư`).
- Không lọc bỏ frame có `wrist.x < 0f || wrist.x > 1f` vì `K.json` clip 0 có `wrist.x = 1.030–1.065` trong toàn bộ 18 frame của cửa sổ; lọc sẽ làm mất toàn bộ dữ liệu khi ký sát mép phải.

## Kiểm chứng

- `:app:compileDebugKotlin --offline` thành công; `git diff --check` đạt.
- Build cài đặt trên máy (`BUILD SUCCESSFUL` trong 15s); chưa ghi nhận kết quả test thực tế trên điện thoại sau thay đổi.


## Chữ còn nhẫm lần
R -> chưa nhận diện được
U -> còn nhẫm lẫn với V