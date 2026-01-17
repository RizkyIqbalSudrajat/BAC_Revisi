package com.bac.backend.repository;

import com.bac.backend.model.RiwayatProses;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RiwayatProsesRepository extends JpaRepository<RiwayatProses, Long> {
    // Untuk mengambil semua riwayat milik laporan tertentu
    List<RiwayatProses> findByLaporanId(Long laporanId);
}