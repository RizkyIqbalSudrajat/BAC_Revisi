package com.bac.backend.controller;

import com.bac.backend.model.Laporan;
import com.bac.backend.model.RiwayatProses;
import com.bac.backend.repository.LaporanRepository;
import com.bac.backend.repository.RiwayatProsesRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/laporan")
@CrossOrigin(origins = "*")
public class LaporanController {

    @Autowired
    private LaporanRepository laporanRepository;

    @Autowired
    private RiwayatProsesRepository riwayatRepository; // Inject Repository Riwayat

    // Folder untuk menyimpan file upload
    private static final String UPLOAD_DIR = "uploads/";

    // 1. BUAT LAPORAN BARU (POST)
    @PostMapping("/create")
    public ResponseEntity<?> createLaporan(
            @RequestParam("judul") String judul,
            @RequestParam("kategori") String kategori,
            @RequestParam("deskripsi") String deskripsi,
            @RequestParam("tempat") String tempat,
            @RequestParam("waktu") String waktu, // Format: yyyy-MM-ddTHH:mm
            @RequestParam("anonim") boolean anonim,
            @RequestParam("namaPelapor") String namaPelapor,
            @RequestParam("nimPelapor") String nimPelapor,
            @RequestParam("programStudi") String programStudi,
            @RequestParam(value = "bukti", required = false) MultipartFile file) {
        try {
            Laporan laporan = new Laporan();
            laporan.setJudulLaporan(judul);
            laporan.setKategori(kategori);
            laporan.setDeskripsi(deskripsi);
            laporan.setTempatKejadian(tempat);
            laporan.setWaktuKejadian(java.time.LocalDateTime.parse(waktu));
            laporan.setAnonim(anonim);
            laporan.setNamaPelapor(namaPelapor);
            laporan.setNimPelapor(nimPelapor);
            laporan.setProgramStudi(programStudi);
            laporan.setStatus("Diterima"); // Default status

            // Handle File Upload
            if (file != null && !file.isEmpty()) {
                // Buat folder jika belum ada
                Path uploadPath = Paths.get(UPLOAD_DIR);
                if (!Files.exists(uploadPath)) {
                    Files.createDirectories(uploadPath);
                }

                // Simpan file dengan nama unik
                String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
                Path filePath = uploadPath.resolve(fileName);
                Files.copy(file.getInputStream(), filePath);

                laporan.setBuktiFoto(fileName);
            }

            laporanRepository.save(laporan);
            return ResponseEntity.ok("Laporan berhasil dikirim!");

        } catch (IOException e) {
            return ResponseEntity.internalServerError().body("Gagal upload file: " + e.getMessage());
        }
    }

    // 2. AMBIL SEMUA LAPORAN (Untuk Admin)
    @GetMapping("/all")
    public List<Laporan> getAllLaporan() {
        return laporanRepository.findAll();
    }

    // 3. AMBIL LAPORAN BERDASARKAN NIM (Untuk Riwayat User)
    @GetMapping("/history/{nim}")
    public List<Laporan> getHistoryByNim(@PathVariable String nim) {
        return laporanRepository.findByNimPelapor(nim);
    }

    // 4. AKSES FILE BUKTI (GET IMAGE/VIDEO)
    @GetMapping("/file/{filename:.+}")
    public ResponseEntity<Resource> getFile(@PathVariable String filename) {
        try {
            Path file = Paths.get(UPLOAD_DIR).resolve(filename);
            Resource resource = new UrlResource(file.toUri());

            if (resource.exists() || resource.isReadable()) {
                return ResponseEntity.ok()
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                        .body(resource);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (MalformedURLException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // 5. UPDATE STATUS LAPORAN (Untuk Admin)
    @PutMapping("/update-status/{id}")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        Optional<Laporan> laporanOpt = laporanRepository.findById(id);
        if (laporanOpt.isPresent()) {
            Laporan laporan = laporanOpt.get();
            laporan.setStatus(payload.get("status"));
            laporanRepository.save(laporan);
            return ResponseEntity.ok("Status berhasil diperbarui.");
        }
        return ResponseEntity.notFound().build();
    }

    // 6. UPDATE CATATAN ADMIN (Untuk Alasan Tolak/Selesai)
    @PutMapping("/update-catatan/{id}")
    public ResponseEntity<?> updateCatatan(@PathVariable Long id, @RequestBody Map<String, String> payload) {
        Optional<Laporan> laporanOpt = laporanRepository.findById(id);
        if (laporanOpt.isPresent()) {
            Laporan laporan = laporanOpt.get();
            laporan.setCatatan(payload.get("catatan"));
            laporanRepository.save(laporan);
            return ResponseEntity.ok("Catatan berhasil disimpan.");
        }
        return ResponseEntity.notFound().build();
    }

    // 7. TAMBAH PROGRESS BARU (Tombol +)
    @PostMapping("/{id}/add-progress")
    public ResponseEntity<?> addProgress(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {

        Optional<Laporan> laporanOpt = laporanRepository.findById(id);
        if (laporanOpt.isPresent()) {
            RiwayatProses riwayat = new RiwayatProses();
            riwayat.setLaporan(laporanOpt.get());

            // Konversi String tanggal (yyyy-MM-dd) ke LocalDate
            riwayat.setTanggal(LocalDate.parse(payload.get("tanggal")));
            riwayat.setDeskripsi(payload.get("deskripsi"));

            riwayatRepository.save(riwayat);
            return ResponseEntity.ok("Progress berhasil ditambahkan!");
        }
        return ResponseEntity.notFound().build();
    }

    // 8. LIHAT PROGRESS BERDASARKAN ID LAPORAN (Untuk Modal Detail)
    @GetMapping("/{id}/progress")
    public ResponseEntity<?> getProgress(@PathVariable Long id) {
        List<RiwayatProses> list = riwayatRepository.findByLaporanId(id);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getLaporanById(@PathVariable Long id) {
        Optional<Laporan> laporan = laporanRepository.findById(id);
        if (laporan.isPresent()) {
            return ResponseEntity.ok(laporan.get());
        }
        return ResponseEntity.notFound().build();
    }
}