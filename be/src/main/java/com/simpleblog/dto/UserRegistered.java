package com.simpleblog.dto;

/** Published once a new row is saved to TB_USER: someone signed in for the first time. */
public record UserRegistered(long id, String email, String provider) {

}
