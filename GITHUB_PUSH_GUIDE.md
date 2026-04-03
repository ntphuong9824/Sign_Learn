# Hướng Dẫn Push Code Lên GitHub Mới

## 🔴 Tình Trạng Hiện Tại
- Repo cũ (`origin-old`) chứa thư mục `ai-service/venv/` quá lớn (~1GB+)
- GitHub từ chối push vì file TensorFlow DLL > 100MB
- Local code hiện tại (**commit 40f03c51**) đã sạch, sẵn sàng push

## ✅ Các Bước Thực Hiện

### 1️⃣ Tạo Repo GitHub Mới (Trên GitHub.com)
1. Đăng nhập vào GitHub: https://github.com/
2. Nhấn **+** (góc trên phải) → **New repository**
3. Điền thông tin:
   - **Repository name**: `Sign_Learn` (hoặc tên khác)
   - **Description**: "Sign Language Learning App with Real-time Pose Recognition"
   - **Public** hoặc **Private** (tùy bạn)
   - **Không** khởi tạo README, .gitignore, hay license (chúng ta push từ local)
4. Nhấn **Create repository**
5. Sao chép URL repo mới (HTTPS hoặc SSH)
   - Ví dụ: `https://github.com/ntphuong9824/Sign_Learn_New.git`

### 2️⃣ Thêm Remote GitHub Mới Vào Local Repo

Thay `YOUR_NEW_REPO_URL` bằng URL vừa sao chép:

```powershell
Set-Location "D:\Project FSoft\signlearn"
git remote add origin https://github.com/YOUR_USERNAME/Sign_Learn_New.git
git remote -v  # Kiểm tra (sẽ thấy cả origin-old và origin)
```

### 3️⃣ Push Master Branch Lên Repo Mới

```powershell
git push -u origin master --force
```

**Chờ khoảng 5-10 phút** để push xong (dung lượng ~750 MB).

### 4️⃣ Xác Nhận Push Thành Công

```powershell
git log --oneline -n 3
git ls-remote origin master
```

Sau đó truy cập GitHub.com để xem branch `master` đã xuất hiện.

### 5️⃣ (Tùy Chọn) Xóa Remote Cũ

Nếu không muốn giữ remote cũ:

```powershell
git remote remove origin-old
```

---

## 📋 Danh Sách Commit Sẽ Push

```
40f03c51 feat: add user/auth DTOs and translation history repository
a283756d fix: update user repository query handling
41849f11 fix ignore lexicons
0912e8ff Prepare project for GitHub
3c82b711 Setup AI service with spoken-to-signed translation pipeline
... (và tất cả commit trước đó)
```

## ⚠️ Lưu Ý Quan Trọng

- **Không push lên `origin-old`** — nó bị khóa vì file quá lớn
- `.gitignore` đã được cập nhật: `ai-service/venv/` sẽ không bao giờ được track lần tới
- Thư mục `ai-service/venv/` vẫn tồn tại trên máy bạn (không bị xóa)
- Nếu muốn tái bản đặt lại thư mục venv:
  ```powershell
  cd ai-service
  python -m venv venv
  .\venv\Scripts\Activate.ps1
  pip install -r requirements.txt
  ```

---

## 🚀 Tiếp Theo

Sau khi push thành công, bạn có thể:
1. Cập nhật local: `git remote rename origin-old origin` (nếu muốn quay lại repo cũ)
2. Hoặc tiếp tục làm việc với `origin` (repo mới) vừa tạo
3. Xóa repo cũ trên GitHub nếu không cần

