package com.library.shared.response;

import java.util.List;

/** The "data" of every list endpoint. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements) {
}
