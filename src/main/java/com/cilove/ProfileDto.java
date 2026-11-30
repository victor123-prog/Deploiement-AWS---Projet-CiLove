package com.cilove;
import java.util.List;
public record ProfileDto(Long id, String firstName, int age, String gender, String city, String bio, List<Long> photos, boolean single) {}
