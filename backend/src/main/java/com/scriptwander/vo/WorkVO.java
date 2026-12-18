package com.scriptwander.vo;

import com.scriptwander.entity.Work;
import lombok.Data;

/**
 * 作品列表项
 */
@Data
public class WorkVO {

    private Long id;

    private String title;

    private String author;

    private String coverUrl;

    private String summary;

    /**
     * 体裁：小说 / 散文 / 诗歌
     */
    private String genre;

    private Long locationCount;

    public static WorkVO of(Work work, long locationCount) {
        WorkVO vo = new WorkVO();
        vo.id = work.getId();
        vo.title = work.getTitle();
        vo.author = work.getAuthor();
        vo.coverUrl = work.getCoverUrl();
        vo.summary = work.getSummary();
        vo.genre = work.getGenre();
        vo.locationCount = locationCount;
        return vo;
    }
}
