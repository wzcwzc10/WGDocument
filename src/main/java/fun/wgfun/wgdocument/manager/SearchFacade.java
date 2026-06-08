package fun.wgfun.wgdocument.manager;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import fun.wgfun.wgdocument.common.ErrorCode;
import fun.wgfun.wgdocument.datasource.DataSource;
import fun.wgfun.wgdocument.datasource.DataSourceRegistry;
import fun.wgfun.wgdocument.datasource.UserDataSource;
import fun.wgfun.wgdocument.exception.BusinessException;
import fun.wgfun.wgdocument.exception.ThrowUtils;
import fun.wgfun.wgdocument.model.dto.search.SearchRequest;
import fun.wgfun.wgdocument.model.dto.user.UserQueryRequest;
import fun.wgfun.wgdocument.model.enums.SearchTypeEnum;
import fun.wgfun.wgdocument.model.vo.SearchVO;
import fun.wgfun.wgdocument.model.vo.UserVO;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.concurrent.CompletableFuture;

/**
 * 搜索门面
 */
@Component
@Slf4j
public class SearchFacade {
    @Resource
    private UserDataSource userDataSource;

    @Resource
    private DataSourceRegistry dataSourceRegistry;

    public SearchVO searchAll(@RequestBody SearchRequest searchRequest, HttpServletRequest request) {
        String type = searchRequest.getType();
        SearchTypeEnum searchTypeEnum = SearchTypeEnum.getEnumByValue(type);
        ThrowUtils.throwIf(StringUtils.isBlank(type), ErrorCode.PARAMS_ERROR);
        String searchText = searchRequest.getSearchText();
        long current = searchRequest.getCurrent();
        long pageSize = searchRequest.getPageSize();
        // 搜索出所有数据
        if (searchTypeEnum == null) {
            CompletableFuture<Page<UserVO>> userTask = CompletableFuture.supplyAsync(() -> {
                UserQueryRequest userQueryRequest = new UserQueryRequest();
                userQueryRequest.setUserName(searchText);
                return userDataSource.doSearch(searchText, current, pageSize);
            });

            CompletableFuture.allOf(userTask).join();
            try {
                Page<UserVO> userVOPage = userTask.get();
                SearchVO searchVO = new SearchVO();
                searchVO.setUserList(userVOPage.getRecords());
                return searchVO;
            } catch (Exception e) {
                log.error("查询异常", e);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "查询异常");
            }
        } else {
            SearchVO searchVO = new SearchVO();
            DataSource<?> dataSource = dataSourceRegistry.getDataSourceByType(type);
            Page<?> page = dataSource.doSearch(searchText, current, pageSize);
            searchVO.setDataList(page.getRecords());
            return searchVO;
        }
    }
}
