package fun.wgfun.wgdocument.controller;

import fun.wgfun.wgdocument.common.BaseResponse;
import fun.wgfun.wgdocument.common.ResultUtils;
import fun.wgfun.wgdocument.manager.SearchFacade;
import fun.wgfun.wgdocument.model.dto.search.SearchRequest;
import fun.wgfun.wgdocument.model.vo.SearchVO;
import fun.wgfun.wgdocument.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * 搜索接口
 */
@RestController
@RequestMapping("/api/search")
@Slf4j
public class SearchController {

    @Resource
    private UserService userService;

    @Resource
    private SearchFacade searchFacade;

    @PostMapping("/all")
    public BaseResponse<SearchVO> searchAll(@RequestBody SearchRequest searchRequest, HttpServletRequest request) {
        return ResultUtils.success(searchFacade.searchAll(searchRequest, request));
    }
}
