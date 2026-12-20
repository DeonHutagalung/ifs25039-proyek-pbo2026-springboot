package org.delcom.ifs25039springbootjam.domain.entity;

/** Ringkasan saldo Time Bank (menit) dan kerugian waktu terbuang (menit + estimasi rupiah). */
public record TimeBankSummary(
        int depositMinutes,
        int withdrawMinutes,
        int balanceMinutes,
        int lossMinutes,
        Long lossRupiah) {
}
