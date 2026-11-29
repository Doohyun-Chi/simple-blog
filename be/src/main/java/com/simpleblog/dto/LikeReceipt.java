package com.simpleblog.dto;

/** The answer to a like or unlike request as in be/apispec.yaml ({@code LikeReceipt}): the key issued for it. */
public record LikeReceipt(String issuedKey) {
}
