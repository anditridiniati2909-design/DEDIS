<?php

date_default_timezone_set('Asia/Makassar');

use Illuminate\Http\Request;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Route;
use App\Http\Controllers\Api\AiConsultationController;
use App\Http\Controllers\Api\ChildController;
use App\Http\Controllers\Api\AuthController;

// ==========================================
// 1. AUTHENTICATION (PUBLIC + RATE LIMITING ANTI BRUTE-FORCE)
// ==========================================
$authPublicRoutes = function () {
    Route::post('/register', [AuthController::class, 'register']);
    Route::post('/login', [AuthController::class, 'login']);
    Route::post('/reset-password', [AuthController::class, 'resetPassword']);
};

// Maksimal 5 percobaan per menit per IP (percobaan ke-6 -> 429 Too Many Requests)
Route::middleware('throttle:5,1')->group(function () use ($authPublicRoutes) {
    Route::prefix('v1')->group($authPublicRoutes);
    Route::group([], $authPublicRoutes);
});

// ==========================================
// 2. ENDPOINT TERLINDUNGI (WAJIB BEARER TOKEN SANCTUM)
// ==========================================
$protectedRoutes = function () {
    // Profil & Sesi Akun
    Route::post('/logout', [AuthController::class, 'logout']);
    Route::get('/me', [AuthController::class, 'me']);
    Route::post('/change-password', [AuthController::class, 'changePassword']);

    // Fitur AI Konsultasi Gizi & Stunting (rate limited agar tidak disalahgunakan)
    Route::post('/chat', [AiConsultationController::class, 'chat'])->middleware('throttle:20,1');

    // Fitur CRUD Data Balita & Pengukuran
    Route::get('/children', [ChildController::class, 'index']);
    Route::get('/children/{id}', [ChildController::class, 'show']);
    Route::post('/children', [ChildController::class, 'store']);
    Route::put('/children/{id}', [ChildController::class, 'update']);
    Route::post('/children/{id}/measurements', [ChildController::class, 'storeMeasurement']);
    Route::delete('/children/{id}', [ChildController::class, 'destroy']);

    // Fitur Chat Konsultasi Kader & Bidan
    Route::get('/messages', function (Request $request) {
        $sender = $request->query('sender');
        $targetRole = $request->query('target_role', 'kader');
        $query = \Illuminate\Support\Facades\DB::table('messages');
        if ($sender) {
            $query->where(function ($q) use ($sender) {
                $q->where('sender_name', $sender)->orWhere('receiver_name', $sender);
            });
        }
        if ($targetRole) {
            $query->where('target_role', $targetRole);
        }
        return response()->json($query->orderBy('created_at', 'asc')->get(), 200);
    });

    Route::post('/messages', function (Request $request) {
        $validated = $request->validate([
            'sender_name' => 'required|string',
            'receiver_name' => 'nullable|string',
            'target_role' => 'nullable|string',
            'message' => 'required|string',
            'created_at' => 'nullable|string'
        ]);

        $createdAt = !empty($validated['created_at']) ? $validated['created_at'] : now()->format('Y-m-d H:i:s');

        $id = \Illuminate\Support\Facades\DB::table('messages')->insertGetId([
            'sender_name' => $validated['sender_name'],
            'receiver_name' => $validated['receiver_name'] ?? 'Kader Posyandu',
            'target_role' => $validated['target_role'] ?? 'kader',
            'message' => $validated['message'],
            'is_read' => 0,
            'created_at' => $createdAt,
            'updated_at' => $createdAt
        ]);

        return response()->json([
            'id' => $id,
            'status' => 'sent',
            'message' => 'Pesan berhasil terkirim ke server',
            'created_at' => $createdAt
        ], 201);
    });

    Route::post('/messages/read', function (Request $request) {
        $reader = $request->input('reader_name');
        $partner = $request->input('partner_name');
        $query = \Illuminate\Support\Facades\DB::table('messages');
        if ($partner) {
            $query->where(function ($q) use ($partner) {
                $q->where('sender_name', $partner)
                  ->orWhere('sender_name', 'like', $partner . '%')
                  ->orWhere('sender_name', 'like', '%Kader%');
            });
        }
        if ($reader) {
            $query->where(function ($q) use ($reader) {
                $q->where('receiver_name', $reader)
                  ->orWhere('receiver_name', 'like', '%Kader%')
                  ->orWhereNull('receiver_name');
            });
        }
        $query->update(['is_read' => 1, 'updated_at' => now()]);
        return response()->json(['status' => 'success', 'message' => 'Pesan telah ditandai sudah dibaca']);
    });

    // Fitur Notifikasi & Pengumuman Server
    Route::get('/notifications', function (Request $request) {
        $targetUser = $request->query('user_name');
        if (!\Illuminate\Support\Facades\Schema::hasTable('notifications')) {
            return response()->json([], 200);
        }
        $query = \Illuminate\Support\Facades\DB::table('notifications');
        if ($targetUser) {
            $query->where(function ($q) use ($targetUser) {
                $q->whereNull('target_user')->orWhere('target_user', '')->orWhere('target_user', $targetUser);
            });
        }
        return response()->json($query->orderBy('created_at', 'desc')->get(), 200);
    });

    Route::post('/notifications', function (Request $request) {
        $validated = $request->validate([
            'title' => 'required|string',
            'content' => 'required|string',
            'sender_role' => 'nullable|string',
            'target_user' => 'nullable|string',
            'created_at' => 'nullable|string'
        ]);

        if (!\Illuminate\Support\Facades\Schema::hasTable('notifications')) {
            \Illuminate\Support\Facades\Schema::create('notifications', function ($table) {
                $table->id();
                $table->string('title');
                $table->text('content');
                $table->string('sender_role')->default('kader');
                $table->string('target_user')->nullable();
                $table->boolean('is_read')->default(false);
                $table->timestamps();
            });
        }

        $createdAt = !empty($validated['created_at']) ? $validated['created_at'] : now()->format('Y-m-d H:i:s');

        $id = \Illuminate\Support\Facades\DB::table('notifications')->insertGetId([
            'title' => $validated['title'],
            'content' => $validated['content'],
            'sender_role' => $validated['sender_role'] ?? 'kader',
            'target_user' => $validated['target_user'] ?? null,
            'is_read' => 0,
            'created_at' => $createdAt,
            'updated_at' => $createdAt
        ]);

        return response()->json(['id' => $id, 'message' => 'Notifikasi berhasil disimpan di server', 'created_at' => $createdAt], 201);
    });

    // Fitur Artikel Edukasi Gizi (Hanya Kader yang boleh tambah/hapus)
    Route::get('/articles', function () {
        if (!\Illuminate\Support\Facades\Schema::hasTable('articles')) {
            return response()->json([], 200);
        }
        $articles = \Illuminate\Support\Facades\DB::table('articles')
            ->orderBy('created_at', 'desc')
            ->get();
        return response()->json($articles, 200);
    });

    Route::post('/articles', function (Request $request) {
        if ($request->user()?->role !== 'kader') {
            Log::warning('[DEDIS-SECURITY] Akses tambah artikel ditolak', [
                'user_id' => $request->user()?->id,
                'role' => $request->user()?->role,
                'ip' => $request->ip(),
            ]);
            return response()->json(['message' => 'Akses ditolak. Hanya Kader Posyandu yang dapat menerbitkan artikel.'], 403);
        }

        $validated = $request->validate([
            'title' => 'required|string',
            'category' => 'nullable|string',
            'age_target' => 'nullable|string',
            'summary' => 'required|string',
            'content' => 'required|string',
            'key_takeaway' => 'nullable|string',
            'author_name' => 'nullable|string',
        ]);

        if (!\Illuminate\Support\Facades\Schema::hasTable('articles')) {
            \Illuminate\Support\Facades\Schema::create('articles', function ($table) {
                $table->id();
                $table->string('title');
                $table->string('category')->default('MPASI');
                $table->string('age_target')->default('Semua Usia');
                $table->text('summary');
                $table->longText('content');
                $table->text('key_takeaway')->nullable();
                $table->string('author_name')->default('Kader Posyandu Anggrek 4');
                $table->timestamps();
            });
        }

        $now = now()->format('Y-m-d H:i:s');
        $id = \Illuminate\Support\Facades\DB::table('articles')->insertGetId([
            'title' => $validated['title'],
            'category' => $validated['category'] ?? 'MPASI',
            'age_target' => $validated['age_target'] ?? 'Semua Usia',
            'summary' => $validated['summary'],
            'content' => $validated['content'],
            'key_takeaway' => $validated['key_takeaway'] ?? $validated['summary'],
            'author_name' => $validated['author_name'] ?? 'Kader Posyandu Anggrek 4',
            'created_at' => $now,
            'updated_at' => $now,
        ]);

        return response()->json([
            'id' => $id,
            'message' => 'Artikel edukasi berhasil diterbitkan ke server',
            'created_at' => $now
        ], 201);
    });

    Route::delete('/articles/{id}', function (Request $request, $id) {
        if ($request->user()?->role !== 'kader') {
            Log::warning('[DEDIS-SECURITY] Akses hapus artikel ditolak', [
                'user_id' => $request->user()?->id,
                'role' => $request->user()?->role,
                'article_id' => $id,
                'ip' => $request->ip(),
            ]);
            return response()->json(['message' => 'Akses ditolak. Hanya Kader Posyandu yang dapat menghapus artikel.'], 403);
        }

        if (!\Illuminate\Support\Facades\Schema::hasTable('articles')) {
            return response()->json(['message' => 'Tabel belum ada'], 404);
        }
        \Illuminate\Support\Facades\DB::table('articles')->where('id', $id)->delete();
        return response()->json(['message' => 'Artikel dihapus'], 200);
    });
};

Route::middleware('auth:sanctum')->group(function () use ($protectedRoutes) {
    Route::prefix('v1')->group($protectedRoutes);
    Route::group([], $protectedRoutes);
});

// ==========================================
// 3. FITUR KODE OTP WHATSAPP (RATE LIMITED)
// ==========================================
$otpRoutes = function () {
    Route::post('/otp/send', function (Request $request) {
        $validated = $request->validate([
            'phone' => 'required|string|min:9|max:20',
        ]);

        $phone = preg_replace('/[^0-9]/', '', $validated['phone']);

        if (!\Illuminate\Support\Facades\Schema::hasTable('otp_codes')) {
            \Illuminate\Support\Facades\Schema::create('otp_codes', function ($table) {
                $table->id();
                $table->string('phone')->index();
                $table->string('code', 6);
                $table->boolean('is_used')->default(false);
                $table->timestamp('expires_at');
                $table->timestamps();
            });
        }

        $code = str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT);
        $now = now();
        $expiresAt = now()->addMinutes(5);

        \Illuminate\Support\Facades\DB::table('otp_codes')
            ->where('phone', $phone)
            ->where('is_used', 0)
            ->update(['is_used' => 1]);

        \Illuminate\Support\Facades\DB::table('otp_codes')->insert([
            'phone' => $phone,
            'code' => $code,
            'is_used' => 0,
            'expires_at' => $expiresAt->format('Y-m-d H:i:s'),
            'created_at' => $now->format('Y-m-d H:i:s'),
            'updated_at' => $now->format('Y-m-d H:i:s'),
        ]);

        $fonnteToken = env('FONNTE_TOKEN');
        if (empty($fonnteToken)) {
            return response()->json([
                'status' => 'error',
                'message' => 'Server WhatsApp Gateway (FONNTE_TOKEN) belum dikonfigurasi di hosting.',
            ], 500);
        }

        try {
            $waTarget = str_starts_with($phone, '0') ? '62' . substr($phone, 1) : $phone;
            $waRes = \Illuminate\Support\Facades\Http::timeout(15)
                ->asForm()
                ->withHeaders(['Authorization' => $fonnteToken])
                ->post('https://api.fonnte.com/send', [
                    'target' => $waTarget,
                    'message' => "*[DEDIS Posyandu Anggrek 4]*\n\nKode OTP verifikasi Anda adalah: *{$code}*\n\nBerlaku selama 5 menit. Jangan berikan kode ini kepada siapa pun.",
                    'countryCode' => '62',
                ]);

            $waJson = $waRes->json();
            if ($waRes->successful() && is_array($waJson) && ($waJson['status'] ?? false) === true) {
                return response()->json([
                    'status' => 'sent_wa',
                    'message' => 'Kode OTP 6 digit telah dikirim ke WhatsApp Anda.',
                ], 200);
            }

            $reason = is_array($waJson) ? ($waJson['reason'] ?? 'Nomor WhatsApp tidak valid atau device Fonnte belum terhubung.') : 'Gagal menghubungi layanan WhatsApp.';
            return response()->json([
                'status' => 'error',
                'message' => 'Gagal mengirim OTP ke WhatsApp: ' . $reason,
            ], 422);
        } catch (\Exception $e) {
            return response()->json([
                'status' => 'error',
                'message' => 'Gagal menghubungi WhatsApp Gateway. Silakan coba lagi.',
            ], 502);
        }
    });

    Route::post('/otp/verify', function (Request $request) {
        $validated = $request->validate([
            'phone' => 'required|string',
            'code' => 'required|string|size:6',
        ]);

        $phone = preg_replace('/[^0-9]/', '', $validated['phone']);

        if (!\Illuminate\Support\Facades\Schema::hasTable('otp_codes')) {
            return response()->json(['valid' => false, 'message' => 'Kode OTP tidak ditemukan.'], 422);
        }

        $record = \Illuminate\Support\Facades\DB::table('otp_codes')
            ->where('phone', $phone)
            ->where('code', $validated['code'])
            ->where('is_used', 0)
            ->where('expires_at', '>=', now()->format('Y-m-d H:i:s'))
            ->orderBy('id', 'desc')
            ->first();

        if (!$record) {
            return response()->json(['valid' => false, 'message' => 'Kode OTP salah atau sudah kedaluwarsa.'], 422);
        }

        \Illuminate\Support\Facades\DB::table('otp_codes')
            ->where('id', $record->id)
            ->update(['is_used' => 1, 'updated_at' => now()->format('Y-m-d H:i:s')]);

        return response()->json(['valid' => true, 'message' => 'Kode OTP berhasil diverifikasi!'], 200);
    });
};

Route::middleware('throttle:5,1')->group(function () use ($otpRoutes) {
    Route::prefix('v1')->group($otpRoutes);
    Route::group([], $otpRoutes);
});
