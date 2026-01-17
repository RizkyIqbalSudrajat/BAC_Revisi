package com.bac.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;

@Entity
@Data
@Table(name = "riwayat_proses")
public class RiwayatProses {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate tanggal; // Tanggal progress

    @Column(columnDefinition = "TEXT")
    private String deskripsi; // Deskripsi progress

    // Relasi: Banyak Riwayat dimiliki oleh 1 Laporan
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "laporan_id")
    @JsonIgnore // Agar tidak loop saat convert ke JSON
    private Laporan laporan;
}