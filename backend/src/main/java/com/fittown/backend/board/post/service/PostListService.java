package com.fittown.backend.board.post.service;

import com.fittown.backend.board.post.dto.PostCategory;
import com.fittown.backend.board.post.dto.PostListCondition;
import com.fittown.backend.board.post.dto.PostListResponse;
import com.fittown.backend.board.post.dto.PostSearchType;
import com.fittown.backend.board.post.repository.PostListRepository;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import org.springframework.stereotype.Service;

@Service
public class PostListService {

    static final int MAX_SIZE = 50;
    static final int MAX_KEYWORD_LENGTH = 100;

    private final PostListRepository repository;

    public PostListService(PostListRepository repository) {
        this.repository = repository;
    }

    /** page는 1부터. 잘못된 page/size는 범위 안으로 맞춘다 */
    public PostListResponse list(int page, int size, String category, String sidoCode,
                                 String sigunguCode, String admCode, String searchType, String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);

        PostCategory postCategory = null;
        if (category != null && !category.isBlank()) {
            postCategory = PostCategory.fromCode(category);
            if (postCategory == null) {
                throw invalid("알 수 없는 말머리예요");
            }
        }
        PostSearchType type = PostSearchType.fromCode(searchType);
        if (type == null) {
            throw invalid("알 수 없는 검색 범위예요");
        }
        String word = blankToNull(keyword);
        if (word != null && word.length() > MAX_KEYWORD_LENGTH) {
            throw invalid("검색어는 " + MAX_KEYWORD_LENGTH + "자까지 쓸 수 있어요");
        }

        PostListCondition condition = new PostListCondition(
                postCategory, blankToNull(sidoCode), blankToNull(sigunguCode), blankToNull(admCode), type, word);

        long total = repository.count(condition);
        // 범위를 넘은 페이지는 조회하지 않는다 (아주 큰 page 로 OFFSET 이 넘치는 것도 막는다)
        long offset = (long) (safePage - 1) * safeSize;
        var posts = offset >= total ? java.util.List.<com.fittown.backend.board.post.dto.PostListItem>of()
                : repository.find(condition, safeSize, (int) offset);
        int totalPages = (int) ((total + safeSize - 1) / safeSize);

        return new PostListResponse(repository.findNotices(), posts, total, safePage, safeSize, totalPages);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, message);
    }
}