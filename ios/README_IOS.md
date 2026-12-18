# Strike 1.0 — Phiên bản iOS (Swift + Metal/SceneKit) & Cross-Play LAN

Thư mục `/ios/` chứa bản dựng gốc bằng **SwiftUI + SceneKit + Network.framework** của game **Strike 1.0**, sử dụng chung dữ liệu bản đồ `cs_italy.obj` và giao thức mạng LAN `HL10` (`TCP 27015` + `UDP 27016` + Bonjour `_halflife10._tcp`) để **iPhone có thể kết nối chơi cùng Android qua Wi-Fi**.

## Cách build file `.ipa` cho iPhone mà KHÔNG cần Mac

1. Đẩy (push) mã nguồn này lên **GitHub** (dùng nút GitHub trong AI Studio).
2. Trên GitHub, mở tab **Actions** → chọn workflow **`Build iOS Unsigned IPA`** → bấm **`Run workflow`** (hoặc tự động chạy khi push lên nhánh `main`).
3. Chờ khoảng 3–5 phút để máy chủ **macOS 15** của GitHub chạy `xcodegen` và biên dịch bản Release.
4. Tải Artifact **`StrikeIOS-unsigned.ipa`** về máy tính hoặc iPhone.
5. Cài lên iPhone bằng **SideStore**, **AltStore**, hoặc **Sideloadly** (bằng Apple ID miễn phí).

## Cách chơi LAN giữa iPhone và Android

1. Cho cả iPhone và Android kết nối **cùng một mạng Wi-Fi** (hoặc phát Hotspot từ một máy cho máy kia bắt).
2. Một máy bấm **Chơi LAN WiFi → Tạo phòng (Host)**, chọn map và chế độ.
3. Máy còn lại (iPhone hoặc Android) sẽ tự động thấy phòng trong danh sách **Phòng đang mở**, hoặc có thể nhập thẳng **IP Wi-Fi** của máy chủ để kết nối.
4. Khi iOS hỏi quyền **"Local Network" (Mạng cục bộ)** ở lần đầu mở phòng, hãy chọn **Allow / Cho phép** để hai máy nhìn thấy nhau.
