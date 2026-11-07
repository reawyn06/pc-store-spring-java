package com.example.website_maytinh.service;

import com.example.website_maytinh.dto.CategoryRow;
import com.example.website_maytinh.entity.Category;
import com.example.website_maytinh.repository.CategoryRepository;
import com.example.website_maytinh.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<Category> findRoots() {
        return categoryRepository.findByParentIsNullOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public Category get(Integer id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"));
    }

    /** id của danh mục này và tất cả danh mục con cháu (để lọc "CPU" ra cả CPU Intel + CPU AMD). */
    @Transactional(readOnly = true)
    public Set<Integer> descendantIds(Integer rootId) {
        Map<Integer, List<Integer>> childrenOf = new HashMap<>();
        for (Category c : categoryRepository.findAll()) {
            if (c.getParent() != null) {
                childrenOf.computeIfAbsent(c.getParent().getId(), k -> new ArrayList<>()).add(c.getId());
            }
        }
        Set<Integer> result = new LinkedHashSet<>();
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(rootId);
        while (!queue.isEmpty()) {
            Integer id = queue.poll();
            if (result.add(id)) queue.addAll(childrenOf.getOrDefault(id, List.of()));
        }
        return result;
    }

    /** Đường dẫn từ gốc tới danh mục (breadcrumb). */
    @Transactional(readOnly = true)
    public List<Category> breadcrumb(Integer id) {
        LinkedList<Category> path = new LinkedList<>();
        Category c = get(id);
        while (c != null) {
            path.addFirst(c);
            c = c.getParent();
        }
        return path;
    }

    /** Cây danh mục làm phẳng theo thứ tự cha -> con, dùng cho bảng admin và ô chọn danh mục. */
    @Transactional(readOnly = true)
    public List<CategoryRow> flatTree() {
        List<CategoryRow> rows = new ArrayList<>();
        for (Category root : findRoots()) addRows(root, 0, rows);
        return rows;
    }

    private void addRows(Category c, int depth, List<CategoryRow> out) {
        out.add(new CategoryRow(c, depth));
        for (Category child : c.getChildren()) addRows(child, depth + 1, out);
    }

    @Transactional
    public void save(Integer id, String name, Integer parentId) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tên danh mục không được để trống");
        if (name.trim().length() > 100) throw new IllegalArgumentException("Tên danh mục tối đa 100 ký tự");
        Category c = id == null ? new Category() : get(id);
        Category parent = null;
        if (parentId != null) {
            if (id != null && descendantIds(id).contains(parentId)) {
                throw new IllegalArgumentException("Không thể chọn chính nó hoặc danh mục con làm danh mục cha");
            }
            parent = get(parentId);
        }
        c.setName(name.trim());
        c.setParent(parent);
        categoryRepository.save(c);
    }

    @Transactional
    public void delete(Integer id) {
        if (categoryRepository.existsByParentId(id)) {
            throw new IllegalStateException("Danh mục còn danh mục con, hãy xóa/di chuyển danh mục con trước");
        }
        if (productRepository.existsByCategoryId(id)) {
            throw new IllegalStateException("Danh mục còn sản phẩm, hãy chuyển sản phẩm sang danh mục khác trước");
        }
        categoryRepository.deleteById(id);
    }
}
