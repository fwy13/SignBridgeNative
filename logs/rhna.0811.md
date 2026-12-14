# Theo dõi thay đổi nhận diện chữ cái — 08/11/2026

## Thay đổi đã thực hiện

- `app/src/main/kotlin/com/fwy13/signbridge/camera/HandTracking.kt` — `FrameSampler.snapshot()`: bắt đầu cung cấp cửa sổ suy luận từ 30 frame. Khi chưa đủ 60 frame, điền 0 ở đầu để giữ đúng tensor 60 × 126 mà model yêu cầu.
- `app/src/main/kotlin/com/fwy13/signbridge/camera/RecognitionSession.kt` — `processAlphabetWindow()`: chỉ xóa bộ đệm sau 5 frame liên tiếp không phát hiện tay. Các frame mất tay trước ngưỡng này không được thêm vào bộ đệm.
- Nhịp chờ giữa các lần suy luận giảm từ 250 ms xuống 60 ms sau khi nhận kết quả trước; thời gian thực tế còn phụ thuộc tốc độ xử lý và frame camera.
- `commitAlphabetPrediction()`: bỏ điều kiện hai lần suy luận liên tiếp cùng chữ. Một lần dự đoán có confidence > 65% được thêm vào kết quả; vẫn chống thêm lặp cùng chữ khi giữ nguyên tay.
- Các đoạn code cũ được giữ nguyên trong comment và có hàm thay thế để đối chiếu.

## Sửa lời gọi suy luận fixture đã chuẩn hóa

- `RecognitionSession.debugAlphabetFixture()`: giữ lời gọi `predictRaw(fixtureFrames)` trong comment, thay bằng hàm sẵn có `predictNormalized(fixtureFrames)`.
- Mục đích: đưa fixture đã chuẩn hóa trực tiếp vào model, tránh chuẩn hóa hoặc đổi slot tay thêm lần nữa trong phép kiểm tra.
- Chưa build/cài lại app hoặc đối chiếu logits trên điện thoại; chưa xác nhận model, thứ tự nhãn và tensor khớp bộ tham chiếu Tester.

## Cửa sổ thời gian và thu chẩn đoán theo yêu cầu

- Thêm `TimedFrameSampler`, giữ `FrameSampler` cũ để đối chiếu; các vị trí chuyển sang bộ đệm mới giữ lời gọi cũ trong comment.
- Chỉ giữ các quan sát trong 2 giây gần nhất, lấy mẫu theo timestamp thành đúng số frame model yêu cầu bằng cách chọn quan sát gần nhất. Không điền frame toàn 0.
- Chờ tối thiểu 1 giây dữ liệu thật và 6 quan sát trước dự đoán đầu tiên. Khoảng gián đoạn trên 500 ms làm khởi động lại bộ đệm; quy tắc mất tay 5 frame liên tiếp vẫn được giữ.
- Mục đích: hạn chế lịch sử động tác cũ kéo dài 8–11 giây và tránh đầu vào khởi động chứa frame toàn 0. Chưa kết luận đây là nguyên nhân duy nhất của O → N/C.
- Đưa trạng thái mở “Ghi mẫu nhận diện sai” từ UI xuống camera bằng cờ cập nhật, không khởi động lại camera khi bật/tắt.
- Chỉ tạo JSON sự kiện và snapshot khi ghi mẫu bật. Mỗi lần đổi trạng thái sẽ xóa lịch sử và snapshot cũ; kết quả trả về muộn chỉ được dùng snapshot nếu thuộc đúng phiên ghi mẫu.
- Thêm log `AlphabetPerf`: FPS, thời gian trung bình chuyển bitmap, tracking, xử lý session, độ dài cửa sổ, kích thước ảnh và thời gian suy luận. Tổng hợp khoảng mỗi giây.
- Kiểm chứng: `:app:compileDebugKotlin --offline` thành công; `git diff --check` đạt; `checks/TimedFrameSamplerCheck.kt` chạy đạt cho khởi động, lấy mẫu không điền 0, sao chép độc lập, timestamp lặp, hết hạn động tác cũ, gián đoạn, reset và đầu vào không hợp lệ.
- Chưa cài/chạy bản mới trên điện thoại; chưa đo cải thiện FPS hoặc xác nhận UI ghi/lưu JSON sau thay đổi. Cần build/cài cập nhật qua USB để kiểm tra.
- Lưu ý: lấy mẫu lại không tạo thêm thông tin từ camera; có thể thay đổi đặc trưng chuyển động. Confidence > 65% vẫn không bảo đảm chữ dự đoán đúng.

## Khôi phục xác nhận hai lần cùng chữ

- `commitAlphabetPrediction()`: chỉ thêm chữ sau hai lần dự đoán liên tiếp cùng nhãn, cả hai có confidence > 65% và nhãn hợp lệ. Nhãn đổi bắt đầu lại từ 1; confidence không đạt hoặc nhãn không hợp lệ xóa bộ đếm.
- Giữ cơ chế chống thêm lặp cùng chữ. Hàm chấp nhận một lần trước đó được giữ trong comment.
- Cửa sổ thời gian và chế độ chẩn đoán giữ nguyên. Kết quả dự đoán tức thời vẫn có thể thay đổi trên màn hình; bộ lọc áp dụng khi thêm ký tự vào kết quả đã ghi nhận.
- Mục đích: giảm chốt nhầm khi chuyển/di chuyển tay; thêm độ trễ khoảng một chu kỳ dự đoán, không bảo đảm sửa được O ổn định bị nhận thành C.
- Kiểm chứng: `:app:compileDebugKotlin --offline` thành công; chưa cài thử trên điện thoại.

## Sửa slot tay HandGCN và chữ hiển thị

- Kiểm tra trực tiếp manifest trên điện thoại: model HandGCN có SHA-256 `d632ebd7cedb77bd9e8cbf0cb5aeeebf11840e8bd092af376a0643ea56c106bd`, `normalizationVersion=hands126_v1`, `swapHandedness=false`. Với cách encode hiện tại, slot vào model ngược Tester.
- `ModelContracts.normalize()`: áp dụng `swapHandedness=true` cho đúng model ID và SHA-256 nói trên. Sửa cấu hình hiệu lực tại điểm đọc chung, không ghi đè manifest trên điện thoại; áp dụng sau khi cài bản app mới và mở lại camera.
- Thêm `CaptureState.confirmedPrediction`; dùng bộ đếm hai lần hiện có để cập nhật. Chữ lớn trong chế độ alphabet hiển thị kết quả đã xác nhận, thay vì dự đoán tức thời.
- Xóa kết quả hiển thị khi nhãn/confidence chưa được xác nhận, lỗi suy luận, reset bộ đệm hoặc mất tay đủ 5 frame. Dữ liệu dự đoán thô vẫn được giữ cho log và ghi mẫu.
- Giữ các dòng thay thế trong comment, tái sử dụng bộ đếm hiện có.
- Kiểm chứng: biên dịch Kotlin đạt; `checks/HandSlotsCheck.kt` chạy đạt cho một tay trái/phải, hai tay, wrist-centering và giữ Z; `git diff --check` đạt. Chưa xác nhận hiệu quả O/C trên điện thoại.

## Đối chiếu số liệu chuẩn hóa và bổ sung log quyết định

- Dữ liệu: hai file `alphabet-errors-1794110230206.json` và `alphabet-errors-1794110196279.json`, tổng cộng 5 mẫu O. Đây không phải tập mẫu Â/Đ/K/H/M/N/X/U.
- Trích đúng hàm `prepareLegacyWord()` từ source `WordEngine.kt`, chạy bằng Kotlin/JVM với cấu hình hiệu lực `swapHandedness=true`, `mirrorInput=false`. Đối chiếu 300 frame (37.800 tọa độ) với `normalizeHands126()` thực tế của Tester sau đổi slot: sai lệch tuyệt đối lớn nhất bằng 0, kể cả Z.
- Phát lại 750 sự kiện detection qua `flattenRealtimeHands()` thực tế của Tester. Đối chiếu với raw frame Native trong JSON sau đổi slot: 0 frame khác nhau. Kết quả này xác minh logic trên cùng detections, không xác minh hai camera/bộ tracking tự tạo ra cùng landmark.
- Không tìm được sai lệch chuẩn hóa cần sửa thêm trên các mẫu này. Không thay ngưỡng, công thức chuẩn hóa hoặc cấu hình ảnh theo suy đoán.
- Log trên điện thoại tại thời điểm kiểm tra không còn đoạn suy luận chữ X/U, nên chưa kết luận X/U bị model đoán sai hay bộ lọc giữ lại.
- `HandTrackingConfig`: ghi hash file task, delegate thực tế (GPU hoặc CPU và lỗi khởi tạo GPU nếu có), kích thước nguồn, cropRect, rotation, bitmap và camera trước/sau. Chỉ ghi lúc khởi tạo/ảnh đầu tiên.
- `AlphabetDecision`: ghi khoảng mỗi giây chữ thô, confidence, số lần ổn định, chữ hiển thị/đã ghi nhận và lý do `invalid_label`, `low_confidence`, `waiting_confirmation`, `confirmed`.
- Giữ khối chọn delegate cũ trong comment, helper mới giữ hành vi thử GPU rồi fallback CPU.
- Kiểm chứng: biên dịch `:app:compileDebugKotlin --offline` thành công, `git diff --check` đạt. Chưa cài bản log mới trên điện thoại; chưa có bằng chứng đã sửa độ chính xác Â/Đ/K/H/M/N/X/U.

## Phân tích mẫu X thực tế

- `x.json` có hai clip nhãn đúng X, pipeline `alphabet-camera-v3-timed`, cùng model hash đã xác minh.
- Model dự đoán S với confidence 89,6273% và 89,7917%. X đứng tại index 28, xác suất tính lại từ toàn bộ logits lần lượt khoảng 0,2712% và 0,0324%.
- Hai cửa sổ đều đủ 60 frame và không có frame toàn 0; lần lượt có 15 và 12 quan sát khác nhau. Clip thứ hai không có tay phụ trong cửa sổ, nên không thể quy cả hai lỗi cho tay phụ.
- Các giá trị trên xác nhận dự đoán sai trong mẫu X này, không phải chỉ do ngưỡng 65% hoặc xác nhận hai lần.
- Đã biên dịch công cụ thử riêng Kotlin-independent Java/Dex trong `build/checks/x-replay` để phát lại cùng model TFLite trên Android, thử slot, mirror-X và frame cuối lặp lại. Đây là phép chẩn đoán, chưa thay đổi pipeline nhận diện.
- Chưa thực thi được phép phát lại: ADB báo `no devices/emulators found` khi chuẩn bị thư mục kiểm tra trên điện thoại. Giữ công cụ và dữ liệu trung gian để dùng tiếp khi USB kết nối lại. Chưa thay đổi app hoặc dữ liệu model trên điện thoại trong bước này.

### Kết quả sau khi kết nối lại USB

- Đã chạy thành công Java/Dex probe qua `app_process` trên điện thoại, dùng thư viện TFLite JNI 1.0.1 và cùng file model cài trong app. Không cài APK mới hoặc thay manifest/model.
- Baseline phát lại khớp logits S và X đã lưu: clip 0 S=5.475523, X=-0.3249724; clip 1 S=6.2366347, X=-1.6899211. Confidence S lần lượt 89,6273% và 89,7917%.
- Đổi slot true/false cho kết quả gần như không đổi trên cả hai clip (sai số số học nhỏ). Lật X vẫn dự đoán S. Lặp duy nhất frame cuối 60 lần vẫn ra S (91,8222% và 89,7895%). Vì vậy không thể giải thích mẫu X này chỉ bằng đổi slot, lật X hoặc lẫn động tác cũ.
- Phải giới hạn nhận định trước: slot raw Native và Tester từng khác nhau, nhưng phép thử model trên hai mẫu X này không cho thấy việc sửa slot cải thiện dự đoán; chưa suy rộng tính bất biến slot cho mọi chữ/mẫu.
- Thử hình học riêng với frame cuối lặp lại: clip 0 chỉ xoay XY +15 độ đã đổi từ S 91,82% sang X 99,26%; thu trục X theo hệ số 0,5625 ở góc 0 cho X 74,92%. Clip 1 không ra X trong lưới thử góc [-90,-60,-45,-30,-15,0,15,30,45,60,90,180] và hệ số X [0,5625;1;1,7777778]. Z giữ nguyên.
- Đây là bằng chứng model nhạy với hình học đầu vào, không phải bằng chứng camera xoay sai 15 độ hoặc bị giãn. Không áp dụng góc/hệ số trên vào app để tránh tối ưu riêng cho một mẫu và làm hỏng chữ khác.
- Kết quả đầy đủ và công cụ phát lại giữ trong `build/checks/x-replay` để dùng lại. Các file probe đã tải lên thư mục kiểm tra riêng trên điện thoại sẽ được dọn sau phép thử.

## Đối chiếu kỹ cách xử lý của Tester

- Tester dùng normalized image landmarks, không dùng world landmarks, không căn xoay bàn tay, không bổ sung palm orientation. Native cũng lấy `landmarks()`; không có cơ sở thêm xoay cố định để bắt chước Tester.
- Tester chỉ lật nhãn handedness để xếp slot, giữ tọa độ X, wrist-center/scale XY từng tay và giữ Z. Các phép đối chiếu 300 frame và 750 detections trước đó đã khớp trên cùng dữ liệu sau sửa slot.
- Tester lưu 60 quan sát gần nhất, bắt đầu từ 15 với zero-padding khi thiếu; Native hiện lấy cửa sổ tối đa 2 giây và lấy mẫu lại. Hai chính sách thời gian không hoàn toàn tương đương. Tuy nhiên lặp một frame X ổn định vẫn ra S nên không thể giải thích riêng lỗi X bằng cửa sổ thời gian.
- Tester dùng history 2 và confidence EMA alpha 0,7, ngưỡng 0,6. Với hai nhãn khác nhau số phiếu hòa, nó chọn nhãn mới nhất. Vì vậy đây không phải điều kiện bắt buộc hai lần cùng chữ. Native giữ điều kiện xác nhận hai lần >0,65 đã được người dùng yêu cầu; không tự đổi sang thuật toán Tester vì chưa có bằng chứng nó sửa dự đoán X → S ổn định.
- Chưa có kích thước camera thực tế và mẫu X nhận đúng của Tester. Giá trị 960×540 trong code chỉ là yêu cầu lý tưởng, không đủ kết luận tỷ lệ thực tế khác Native. ADB không có thiết bị ở lần kiểm tra mới, không thay đổi app trên điện thoại.
- Sửa phần xuất dữ liệu trong `SignBridge-Tflite-Tester/js/runtime/recognition.js`: giữ payload cũ trong comment; lưu cửa sổ đã suy luận và kết quả theo cùng một bộ, xóa khi reset/mất tay đủ 5 frame. JSON bổ sung kích thước video và frameRate/facingMode tại lúc gửi suy luận, cấu hình tracking và model ID. Không xuất deviceId.
- Lý do: payload trước chỉ lấy ring hiện tại nên không đảm bảo trùng đầu vào của kết quả đang hiển thị. Bản mới cho phép thu mẫu đối chiếu chỉ bằng nút xuất hiện có.
- Kiểm chứng: 56 tests đạt trong các file `windowExport.test.js`, `preprocess.test.js`, `handIdentity.test.js`, `realtimeFlatten.test.js`; `git diff --check` đạt. Tests mới kiểm tra ghép đúng prediction/input, giữ thông tin camera lúc suy luận dù video đổi kích thước, bỏ prediction cũ sau reset và không xuất deviceId.
- Chưa thay đổi pipeline nhận diện Native trong lượt này. Chưa xác nhận sửa độ chính xác X; cần một JSON X đúng từ Tester để so với X sai Native.

## Chuyển sang điều tra và sửa riêng Native

- Theo yêu cầu mới, không tiếp tục yêu cầu mẫu hoặc chạy Tester. Dùng code Native và các JSON/log đã có.
- Phát hiện nhịp gửi suy luận có thêm một callback camera chờ: `consumeOutcome()` đặt lại thời gian ngay khi nhận kết quả, sau đó gate 60 ms luôn chưa đạt trong cùng callback. Ở FPS thấp, phải đợi frame tiếp theo mới gửi tiếp dù worker đã rảnh.
- Sửa: lưu `lastSubmissionTime` khi một request được chấp nhận trong `submit()`, không đặt lại mốc khi nhận kết quả. Gate vẫn yêu cầu ít nhất 60 ms giữa các lần gửi và `predicting` vẫn chặn chạy chồng lấn.
- Giữ các dòng cũ trong comment. Không đổi model, chuẩn hóa, ngưỡng confidence, hai lần xác nhận hoặc cửa sổ 2 giây.
- Rà lại timestamp mẫu X: clip thứ hai có một khoảng 511 ms khi vẫn thấy tay ở hai đầu, vượt ngưỡng reset 500 ms. Đây có thể làm gián đoạn cửa sổ, chưa phải nguyên nhân X bị nhận S ổn định. Chưa đổi ngưỡng theo một trường hợp.
- Tại lúc kiểm tra, ADB không có thiết bị kết nối; chưa đo lợi ích thực tế của sửa cadence trên điện thoại. Không kết luận đã cải thiện accuracy.
- Sửa thêm reset do gián đoạn: đổi ngưỡng 500 ms thành 2000 ms, bằng độ dài cửa sổ. Một frame trễ 511 ms không còn buộc thu lại tối thiểu 1 giây; các quan sát cũ vẫn bị loại theo cửa sổ 2 giây. Quy tắc mất tay 5 frame liên tiếp giữ nguyên. Dòng ngưỡng cũ được giữ trong comment.
- Bổ sung kiểm tra hồi quy: giữ cửa sổ sau frame trễ 511 ms và reset khi gián đoạn vượt 2 giây.
- Kiểm chứng bản cuối: `TimedFrameSamplerCheck` chạy đạt, `:app:compileDebugKotlin --offline` thành công và `git diff --check` đạt. Chưa cài/chạy bản mới trên điện thoại.

## Chữ còn nhẫm lần
Â
Đ
K
H
P
M
N
T hơi kém 
### Comment trước
Tốt: A B D E G O P Q R V Y 
Còn bị lẫn:
• C -> D: đã cải tiện 1 xíu
• H-> G: còn nhẫm lần
• L -> G: đã cải thiện 
• M<->N: Còn nhẫm
• T->A: đã cải thiện
Chữ X không nhận diện được: chưa cải thiện
Chữ U không nhận diện được: chưa nhận diện được


