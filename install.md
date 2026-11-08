# Cài đặt và chạy SignBridgeNative

Hướng dẫn này ưu tiên chạy trên điện thoại Android thật để không phải cài Android Emulator. Laptop vẫn cần build app và lưu Gradle/SDK cache; cách kết nối USB hay Wi-Fi hầu như không ảnh hưởng dung lượng.

## Yêu cầu

- Điện thoại Android 8.0 trở lên (API 26+); Wireless Debugging cần Android 11 trở lên.
- JDK 17 cho Android Gradle Plugin 8.x.
- Android SDK Platform 35, Build-Tools 35.0.0 và Platform-Tools.
- Kết nối Internet trong lần đầu để tải Gradle và thư viện. Muốn tải model hoặc dùng dịch vụ trực tuyến thì điện thoại cũng cần Internet.

## Cài SDK để tiết kiệm dung lượng

1. Cài Android Studio hoặc mở bản đã cài, rồi vào **Tools → SDK Manager**.
2. Giữ SDK ở vị trí hiện tại để tránh tạo thêm một bản SDK khác.
3. Chỉ cài **Android SDK Platform 35**, **Android SDK Build-Tools 35.0.0** và **Android SDK Platform-Tools**.
4. Bỏ chọn Android Emulator, System Images và các SDK không dùng. Không cần cài NDK/CMake cho cấu hình dự án hiện tại.
5. Vào **Settings → Build, Execution, Deployment → Build Tools → Gradle**, chọn Gradle JDK 17.

Android Studio cần thiết nếu muốn đặt breakpoint và debug từng dòng code. Nếu chỉ cần cài app và xem log, có thể dùng Android Command-line Tools cùng Gradle Wrapper mà không cài Android Studio. [Tải Android Studio và Command-line Tools](https://developer.android.com/studio).

## Lưu ý phiên bản Gradle của dự án

Dự án hiện cấu hình Android Gradle Plugin 8.9.2 và Gradle Wrapper 9.6.0. Hãy thử Sync/Build nguyên trạng trước. Theo bảng tương thích chính thức, Gradle 8.11.1 là phiên bản dùng với AGP 8.9; nếu Sync/Build báo lỗi tương thích phiên bản, đổi `distributionUrl` trong `gradle/wrapper/gradle-wrapper.properties` thành:

```properties
distributionUrl=https\://services.gradle.org/distributions/gradle-8.11.1-bin.zip
```

[Bảng tương thích AGP 8.9](https://developer.android.com/build/releases/agp-8-9-0-release-notes) · [JDK cho Android builds](https://developer.android.com/build/jdks)

## Kết nối điện thoại bằng cáp USB

1. Trên điện thoại, vào **Cài đặt → Giới thiệu điện thoại → Thông tin phần mềm** và chạm **Build number / Số hiệu bản dựng** 7 lần để bật Tùy chọn nhà phát triển.
2. Vào **Tùy chọn nhà phát triển** và bật **USB debugging**.
3. Dùng cáp có truyền dữ liệu, mở khóa điện thoại và chấp nhận lời nhắc cho phép USB debugging.
4. Mở PowerShell tại thư mục gốc `SignBridgeNative`, kiểm tra thiết bị:

   ```powershell
   adb devices -l
   ```

   Nếu thiết bị hiện `unauthorized`, hãy mở khóa điện thoại và chấp nhận lời nhắc. Nếu không thấy thiết bị, thử cáp/cổng USB khác; một số hãng cần driver USB trên Windows.

## Mở, chạy và debug trong Android Studio

1. Mở thư mục gốc `SignBridgeNative` trong Android Studio; không mở riêng thư mục `app`.
2. Chờ Gradle Sync hoàn tất. Lần đầu có thể mất thời gian để tải Gradle và các thư viện.
3. Chọn điện thoại trong danh sách thiết bị chạy.
4. Đặt breakpoint bằng cách bấm lề trái cạnh dòng code cần dừng.
5. Chọn cấu hình `app` và bấm **Debug** (biểu tượng con bọ). Android Studio sẽ build, cài và mở app trên điện thoại.
6. Cho phép quyền Camera khi app yêu cầu.

## Chạy bằng dòng lệnh

Kết nối điện thoại trước. Mở PowerShell tại thư mục gốc `SignBridgeNative`. Kiểm tra vị trí hiện tại:

```powershell
Get-Location
```

Kết quả cần kết thúc bằng `SignBridgeNative`. Sau đó kiểm tra ADB và kết nối điện thoại:

```powershell
adb version
adb devices -l
```

`adb version` in phiên bản ADB. `adb devices -l` liệt kê thiết bị đã kết nối; trạng thái cần là `device`. Nếu là `unauthorized`, mở khóa điện thoại và chấp nhận lời nhắc USB debugging. Nếu danh sách trống, kiểm tra cáp dữ liệu, cổng USB hoặc driver của hãng điện thoại.

Để build và cài app lên điện thoại:

```powershell
.\gradlew.bat installDebug
```

Lần đầu, Gradle Wrapper tải phiên bản Gradle đã cấu hình và các thư viện cần thiết. Lệnh này build rồi cài app, nhưng không mở cửa sổ debugger để dừng tại breakpoint. Sau khi cài, mở app trên điện thoại. [Build và cài bằng Gradle](https://developer.android.com/build/building-cmdline).

Muốn chỉ build APK mà chưa cài, dùng:

```powershell
.\gradlew.bat assembleDebug
```

APK được tạo tại `app/build/outputs/apk/debug/app-debug.apk`. Muốn xem log trực tiếp, chạy:

```powershell
adb logcat
```

Dừng log bằng `Ctrl+C`. Để đặt breakpoint và bước qua từng dòng code, mở dự án trong Android Studio, chọn điện thoại rồi bấm **Debug app**.

## Kết nối qua hotspot và Wireless Debugging

1. Bật Mobile hotspot trên laptop và kết nối điện thoại vào hotspot đó.
2. Trên điện thoại Android 11+, vào **Tùy chọn nhà phát triển → Wireless debugging → Pair device with pairing code**. Điện thoại sẽ hiện địa chỉ IP, cổng ghép nối và mã dùng một lần.
3. Trong PowerShell, chạy lệnh trực tiếp với IP và cổng ghép nối đang hiện trên điện thoại. Thay cả hai placeholder bằng giá trị thật trước khi chạy:

   ```powershell
   adb pair "<IP_DIEN_THOAI>:<CONG_GHEP_NOI>"
   ```

   Khi ADB hỏi pairing code, nhập mã trên điện thoại.

4. Quay lại màn hình Wireless debugging chính trên điện thoại. Ghi lại địa chỉ IP và cổng kết nối đang hiển thị (cổng này có thể khác cổng ghép nối), rồi thay placeholder và chạy:

   ```powershell
   adb connect "<IP_DIEN_THOAI>:<CONG_KET_NOI>"
   adb devices -l
   ```

   Khi trạng thái thiết bị là `device`, chạy lệnh `installDebug` đã nêu ở trên hoặc chọn điện thoại trong Android Studio rồi bấm **Debug**.

ADB cần laptop và điện thoại ở cùng mạng nội bộ; không cần Wi-Fi công cộng. Nếu muốn app tải model hoặc gọi dịch vụ trực tuyến, hotspot cần chia sẻ Internet cho điện thoại. [Hướng dẫn ADB Wi-Fi](https://developer.android.com/studio/run/device).

## Tải model nhận diện

Sau khi mở app, vào **Models → GitHub Releases**, làm mới danh sách và cài một release có model phù hợp. Model được tải vào điện thoại; bước này cần Internet. Repo chỉ đóng gói fixture thử nghiệm, không chứa sẵn đầy đủ model nhận diện.

Dự án có thư viện ExecuTorch ARMv8-A tại `app/libs`. Nếu cần kiểm tra kiến trúc điện thoại, chạy:

```powershell
adb shell getprop ro.product.cpu.abi
```

Điện thoại ARM64 thường trả về `arm64-v8a`.
