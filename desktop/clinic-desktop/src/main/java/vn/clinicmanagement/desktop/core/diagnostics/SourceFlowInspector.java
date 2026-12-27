package vn.clinicmanagement.desktop.core.diagnostics;

import com.sun.source.tree.*;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;

import javax.lang.model.element.*;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.swing.*;
import javax.swing.text.DefaultHighlighter;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Phân tích luồng gọi trong mã nguồn dự án. Không thực thi sự kiện được chọn. */
public final class SourceFlowInspector {
    private SourceFlowInspector() {}

    private static final int MAX_DEPTH = 24;
    private static final int MAX_NODES = 1500;
    private static final java.util.concurrent.Semaphore ANALYSIS_SLOT = new java.util.concurrent.Semaphore(1, true);
    private static final Pattern SQL = Pattern.compile("(?is)^\\s*(SELECT|INSERT\\s+INTO|UPDATE|DELETE\\s+FROM|MERGE|WITH)\\b");
    private static final List<String> MODULES = List.of("clinic-desktop", "clinic-application",
            "clinic-domain", "clinic-infrastructure");

    /** line là dòng khai báo hoặc SQL, callLine là dòng gọi trong method cha. */
    public record Location(Path file, int line, int callLine, String className, String method,
                           String kind, String detail) {
        @Override public String toString() {
            String name = className.isEmpty() ? method : className + "." + method;
            return "[" + kind + "] " + name + (file == null ? "" :
                    "  " + file.getFileName() + ":" + line) +
                    (callLine > 0 ? " (gọi dòng " + callLine + ")" : "");
        }
    }
    public record Node(Location location, List<Node> children) {}
    public record Result(Node root, int uniqueMethods, boolean truncated, String message) {}

    /** Tìm thư mục desktop từ thư mục chạy ứng dụng. */
    static Path projectRoot(Path start) {
        Path p = start.toAbsolutePath().normalize();
        for (int i = 0; p != null && i < 8; i++, p = p.getParent()) {
            if (Files.isDirectory(p.resolve("clinic-desktop/src/main/java"))) return p;
            if (Files.isDirectory(p.resolve("desktop/clinic-desktop/src/main/java"))) return p.resolve("desktop");
        }
        return null;
    }

    public static Result trace(DevUiInspector.InspectionResult selection) throws IOException {
        Path root = projectRoot(Path.of(System.getProperty("user.dir", ".")));
        if (root == null) return unavailable("Không tìm thấy thư mục mã nguồn desktop.");
        return trace(root, selection);
    }

    static Result trace(Path root, DevUiInspector.InspectionResult selection) throws IOException {
        if (selection.fieldName().isBlank() || selection.ownerClassName().isBlank())
            return unavailable("Chưa xác định được biến và lớp chứa thành phần này.");
        var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
        if (compiler == null) return unavailable("Cần chạy bằng JDK có Java Compiler để phân tích mã nguồn.");
        Path source = root.resolve(DevUiInspector.toSourceRelativePath(selection.ownerClassName()));
        if (!Files.isRegularFile(source)) return unavailable("Không tìm thấy file " + source.getFileName());

        // Tìm các lớp triển khai bằng chỉ mục khai báo, sau đó dùng javac để phân giải lời gọi.
        Map<String, Set<String>> implementations = implementationIndex(root);
        var diagnostics = new javax.tools.DiagnosticCollector<javax.tools.JavaFileObject>();
        try (var fm = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            String sourcePath = String.join(java.io.File.pathSeparator, MODULES.stream()
                    .map(m -> root.resolve(m + "/src/main/java").toString()).toList());
            var files = fm.getJavaFileObjectsFromPaths(List.of(source));
            var task = (JavacTask) compiler.getTask(null, fm, diagnostics,
                    List.of("-proc:none", "-implicit:none", "-Xprefer:source", "-sourcepath", sourcePath,
                            "-classpath", System.getProperty("java.class.path", ".")), null, files);
            var units = task.parse();
            task.analyze();
            var trees = Trees.instance(task);
            var walker = new Walker(trees, task.getElements(), task.getTypes(), implementations);
            for (CompilationUnitTree unit : units) {
                walker.findEntry(unit, selection.fieldName());
            }
            if (walker.entries.isEmpty())
                return unavailable("Không tìm thấy listener của biến " + selection.fieldName() + " trong file nguồn.");
            List<Node> children = new ArrayList<>();
            for (Entry entry : walker.entries) {
                Node n = walker.method(entry.method(), entry.line(), 0, new HashSet<>());
                if (n != null) children.add(n);
            }
            var loc = new Location(source, walker.entryLine, 0, selection.ownerClassName(),
                    selection.fieldName(), "UI", "");
            return new Result(new Node(loc, List.copyOf(children)), walker.seen.size(), walker.truncated,
                    "Phân tích tĩnh. Các nhánh có thể xảy ra, kể cả nhánh chưa chạy.");
        } catch (RuntimeException ex) {
            throw new IOException("Không thể phân tích mã nguồn: " + ex.getMessage(), ex);
        }
    }

    private static Result unavailable(String message) {
        return new Result(new Node(new Location(null, 0, 0, "", message, "Thông tin", ""), List.of()),
                0, false, message);
    }

    private static String simple(String name) {
        int i = name.lastIndexOf('.');
        return i < 0 ? name : name.substring(i + 1);
    }

    private record FileStamp(long size, java.nio.file.attribute.FileTime modified) {}
    private record FileIndex(FileStamp stamp, Map<String, Set<String>> declarations) {}
    private static Path cachedRoot;
    private static Map<Path, FileIndex> cachedFiles = Map.of();

    /**
     * Chỉ lưu tên lớp và dấu thời gian giữa các lần truy. Cây cú pháp và javac context
     * được giải phóng sau mỗi lô; file thay đổi được lập chỉ mục lại.
     */
    private static synchronized Map<String, Set<String>> implementationIndex(Path root) throws IOException {
        checkCancellation();
        root = root.toAbsolutePath().normalize();
        if (!root.equals(cachedRoot)) {
            cachedRoot = root;
            cachedFiles = Map.of();
        }
        Map<Path, FileIndex> current = new HashMap<>();
        Map<Path, FileStamp> changed = new LinkedHashMap<>();
        for (String module : MODULES) {
            Path dir = root.resolve(module + "/src/main/java");
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> paths = Files.walk(dir)) {
                for (Path file : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                    checkCancellation();
                    var attrs = Files.readAttributes(file, java.nio.file.attribute.BasicFileAttributes.class);
                    var stamp = new FileStamp(attrs.size(), attrs.lastModifiedTime());
                    FileIndex previous = cachedFiles.get(file);
                    if (previous != null && previous.stamp().equals(stamp)) current.put(file, previous);
                    else changed.put(file, stamp);
                }
            }
        }
        if (!changed.isEmpty()) {
            var compiler = javax.tools.ToolProvider.getSystemJavaCompiler();
            var files = new ArrayList<>(changed.keySet());
            for (int from = 0; from < files.size(); from += 64) {
                checkCancellation();
                List<Path> batch = files.subList(from, Math.min(from + 64, files.size()));
                var diagnostics = new javax.tools.DiagnosticCollector<javax.tools.JavaFileObject>();
                try (var fm = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
                    var task = (JavacTask) compiler.getTask(null, fm, diagnostics, List.of("-proc:none"), null,
                            fm.getJavaFileObjectsFromPaths(batch));
                    for (CompilationUnitTree unit : task.parse()) {
                        Path file = Path.of(unit.getSourceFile().toUri());
                        String pkg = unit.getPackageName() == null ? "" : unit.getPackageName().toString() + ".";
                        Map<String, Set<String>> declarations = new HashMap<>();
                        for (Tree decl : unit.getTypeDecls()) {
                            if (!(decl instanceof ClassTree cls) || cls.getSimpleName().length() == 0) continue;
                            String full = pkg + cls.getSimpleName();
                            if (cls.getKind() != Tree.Kind.INTERFACE &&
                                    !cls.getModifiers().getFlags().contains(Modifier.ABSTRACT)) {
                                for (Tree parent : cls.getImplementsClause()) {
                                    String name = parent.toString().replaceAll("<.*", "");
                                    declarations.computeIfAbsent(simple(name), k -> new LinkedHashSet<>()).add(full);
                                }
                            }
                            // Ghi nhận file chứa adapter ẩn danh, kể cả trong factory.
                            new TreeScanner<Void, Void>() {
                                @Override public Void visitNewClass(NewClassTree n, Void unused) {
                                    if (n.getClassBody() != null) {
                                        String base = n.getIdentifier().toString().replaceAll("<.*", "");
                                        declarations.computeIfAbsent("@" + simple(base), k -> new LinkedHashSet<>()).add(full);
                                    }
                                    return super.visitNewClass(n, unused);
                                }
                            }.scan(cls, null);
                        }
                        FileStamp stamp = changed.get(file);
                        if (stamp != null) current.put(file, new FileIndex(stamp, declarations));
                    }
                }
            }
        }
        cachedFiles = current;
        Map<String, Set<String>> index = new HashMap<>();
        for (FileIndex entry : current.values()) {
            entry.declarations().forEach((name, classes) ->
                    index.computeIfAbsent(name, k -> new LinkedHashSet<>()).addAll(classes));
        }
        return index;
    }

    private static void checkCancellation() {
        if (Thread.currentThread().isInterrupted())
            throw new java.util.concurrent.CancellationException("Đã hủy phân tích.");
    }

    private record Entry(ExecutableElement method, int line) {}

    private static final class Walker {
        final Trees trees;
        final Elements elements;
        final Types types;
        final Map<String, Set<String>> implementations;
        final List<Entry> entries = new ArrayList<>();
        final Set<String> seen = new HashSet<>();
        final Set<String> sqlLocations = new HashSet<>();
        final Map<String, List<ExecutableElement>> targetCache = new HashMap<>();
        final Map<String, List<TreePath>> callbackCache = new HashMap<>();
        final Set<String> expandedCallbacks = new HashSet<>();
        int entryLine;
        int nodes;
        boolean truncated;

        Walker(Trees trees, Elements elements, Types types, Map<String, Set<String>> implementations) {
            this.trees = trees; this.elements = elements; this.types = types;
            this.implementations = implementations;
        }
        int line(TreePath path) {
            var unit = path.getCompilationUnit();
            long pos = trees.getSourcePositions().getStartPosition(unit, path.getLeaf());
            return pos < 0 ? 0 : (int) unit.getLineMap().getLineNumber(pos);
        }
        Path file(TreePath path) {
            try { return Path.of(path.getCompilationUnit().getSourceFile().toUri()); }
            catch (Exception ex) { return null; }
        }
        void findEntry(CompilationUnitTree unit, String field) {
            new TreePathScanner<Void, Void>() {
                @Override public Void visitMethodInvocation(MethodInvocationTree call, Void unused) {
                    if (call.getMethodSelect() instanceof MemberSelectTree sel &&
                            sel.getIdentifier().toString().startsWith("add") &&
                            sel.getIdentifier().toString().endsWith("Listener") &&
                            (sel.getExpression().toString().equals(field) ||
                             sel.getExpression().toString().equals("this." + field))) {
                        entryLine = line(getCurrentPath());
                        // Chỉ lấy lời gọi trong listener của thành phần đã chọn.
                        for (ExpressionTree arg : call.getArguments()) {
                            TreePath argPath = new TreePath(getCurrentPath(), arg);
                            new TreePathScanner<Void, Void>() {
                                @Override public Void visitMethodInvocation(MethodInvocationTree m, Void u) {
                                    Element el = trees.getElement(getCurrentPath());
                                    if (el instanceof ExecutableElement method && isProject(method))
                                        entries.add(new Entry(method, line(getCurrentPath())));
                                    return super.visitMethodInvocation(m, u);
                                }
                                @Override public Void visitMemberReference(MemberReferenceTree ref, Void u) {
                                    Element el = trees.getElement(getCurrentPath());
                                    if (el instanceof ExecutableElement method && isProject(method))
                                        entries.add(new Entry(method, line(getCurrentPath())));
                                    return super.visitMemberReference(ref, u);
                                }
                            }.scan(argPath, null);
                        }
                    }
                    return super.visitMethodInvocation(call, unused);
                }
            }.scan(unit, null);
        }
        boolean isProject(ExecutableElement method) {
            return method.getEnclosingElement() instanceof TypeElement type &&
                    type.getQualifiedName().toString().startsWith("vn.clinicmanagement.");
        }
        String key(ExecutableElement method) {
            return method.getEnclosingElement() + "#" + method;
        }
        List<ExecutableElement> targets(ExecutableElement method) {
            return targetCache.computeIfAbsent(key(method), ignored -> findTargets(method));
        }
        List<ExecutableElement> findTargets(ExecutableElement method) {
            if (!(method.getEnclosingElement() instanceof TypeElement owner) ||
                    owner.getKind() != ElementKind.INTERFACE) return List.of(method);
            List<ExecutableElement> result = new ArrayList<>();
            for (String name : implementations.getOrDefault(owner.getSimpleName().toString(), Set.of())) {
                TypeElement impl;
                try { impl = elements.getTypeElement(name); } catch (RuntimeException ex) { continue; }
                if (impl == null || !types.isSubtype(types.erasure(impl.asType()), types.erasure(owner.asType()))) continue;
                for (Element member : elements.getAllMembers(impl)) {
                    if (member instanceof ExecutableElement candidate &&
                            candidate.getSimpleName().contentEquals(method.getSimpleName()) &&
                            elements.overrides(candidate, method, impl)) {
                        result.add(candidate);
                        break;
                    }
                }
            }
            return result.isEmpty() ? List.of(method) : result;
        }
        List<TreePath> callbacks(TypeElement owner, TreePath call) {
            String cacheKey = owner.getQualifiedName() + "@" + call.getCompilationUnit().getSourceFile().toUri();
            return callbackCache.computeIfAbsent(cacheKey, ignored -> {
                Set<CompilationUnitTree> units = new LinkedHashSet<>();
                units.add(call.getCompilationUnit());
                TreePath ownerPath = trees.getPath(owner);
                if (ownerPath != null) units.add(ownerPath.getCompilationUnit());
                for (String factory : implementations.getOrDefault("@" + owner.getSimpleName(), Set.of())) {
                    TypeElement type = elements.getTypeElement(factory);
                    TreePath path = type == null ? null : trees.getPath(type);
                    if (path != null) units.add(path.getCompilationUnit());
                }
                List<TreePath> found = new ArrayList<>();
                for (CompilationUnitTree unit : units) {
                    new TreePathScanner<Void, Void>() {
                        boolean matches(TreePath p) {
                            TypeMirror type = trees.getTypeMirror(p);
                            return type != null && types.isSameType(types.erasure(type), types.erasure(owner.asType()));
                        }
                        @Override public Void visitLambdaExpression(LambdaExpressionTree lambda, Void u) {
                            if (elements.isFunctionalInterface(owner) && matches(getCurrentPath())) {
                                found.add(getCurrentPath());
                                return null;
                            }
                            return super.visitLambdaExpression(lambda, u);
                        }
                        @Override public Void visitNewClass(NewClassTree n, Void u) {
                            if (n.getClassBody() != null &&
                                    matches(new TreePath(getCurrentPath(), n.getIdentifier()))) {
                                found.add(getCurrentPath());
                                return null;
                            }
                            return super.visitNewClass(n, u);
                        }
                    }.scan(unit, null);
                }
                return List.copyOf(found);
            });
        }
        Node callMethod(ExecutableElement callee, TreePath call, int depth, Set<String> ancestors) {
            // Tìm lambda và adapter ẩn danh khi chưa có lớp triển khai cụ thể.
            if (callee.getEnclosingElement() instanceof TypeElement owner &&
                    owner.getKind() == ElementKind.INTERFACE && targets(callee).equals(List.of(callee)) &&
                    depth <= MAX_DEPTH && nodes < MAX_NODES) {
                List<Node> candidates = new ArrayList<>();
                for (TreePath path : callbacks(owner, call)) {
                    String callbackKey = "callback:" + file(path) + ":" + line(path) + ":" + callee.getSimpleName();
                    if (path.getLeaf() instanceof LambdaExpressionTree && !expandedCallbacks.add(callbackKey)) {
                        candidates.add(new Node(new Location(file(path), line(path), line(call),
                                simple(owner.getQualifiedName().toString()), callee.getSimpleName() + "()",
                                "Đã có trong cây", callbackKey), List.of()));
                        continue;
                    }
                    if (ancestors.contains(callbackKey)) continue;
                    Set<String> next = new HashSet<>(ancestors);
                    next.add(callbackKey);
                    if (path.getLeaf() instanceof LambdaExpressionTree lambda) {
                        if (++nodes > MAX_NODES) { truncated = true; break; }
                        List<Node> calls = new ArrayList<>();
                        new TreePathScanner<Void, Void>() {
                            @Override public Void visitMethodInvocation(MethodInvocationTree invocation, Void ignored) {
                                Element el = trees.getElement(getCurrentPath());
                                if (el instanceof ExecutableElement m && isProject(m)) {
                                    Node n = callMethod(m, getCurrentPath(), depth + 1, next);
                                    if (n != null) calls.add(n);
                                }
                                return super.visitMethodInvocation(invocation, ignored);
                            }
                            @Override public Void visitMemberReference(MemberReferenceTree ref, Void ignored) {
                                Element el = trees.getElement(getCurrentPath());
                                if (el instanceof ExecutableElement m && isProject(m)) {
                                    Node n = callMethod(m, getCurrentPath(), depth + 1, next);
                                    if (n != null) calls.add(n);
                                }
                                return null;
                            }
                        }.scan(new TreePath(path, lambda.getBody()), null);
                        candidates.add(new Node(new Location(file(path), line(path), line(call),
                                simple(owner.getQualifiedName().toString()), callee.getSimpleName() + "()",
                                "Lambda có thể", callbackKey), List.copyOf(calls)));
                    } else if (path.getLeaf() instanceof NewClassTree n && n.getClassBody() != null) {
                        TreePath body = new TreePath(path, n.getClassBody());
                        for (Tree member : n.getClassBody().getMembers()) {
                            if (member instanceof MethodTree m && m.getName().contentEquals(callee.getSimpleName()) &&
                                    m.getParameters().size() == callee.getParameters().size()) {
                                Element el = trees.getElement(new TreePath(body, m));
                                if (el instanceof ExecutableElement method) {
                                    Node child = direct(method, line(call), depth, next);
                                    if (child != null) candidates.add(child);
                                }
                            }
                        }
                    }
                }
                if (!candidates.isEmpty()) return new Node(new Location(null, 0, line(call),
                        simple(owner.getQualifiedName().toString()), callee.getSimpleName() + "()",
                        "Callback có thể", ""), List.copyOf(candidates));
            }
            return method(callee, line(call), depth, ancestors);
        }
        Node method(ExecutableElement original, int callLine, int depth, Set<String> ancestors) {
            checkCancellation();
            if (nodes >= MAX_NODES || depth > MAX_DEPTH) { truncated = true; return null; }
            List<ExecutableElement> resolved = targets(original);
            if (resolved.size() > 1) {
                List<Node> children = new ArrayList<>();
                for (var candidate : resolved) {
                    Node child = direct(candidate, callLine, depth, ancestors);
                    if (child != null) children.add(child);
                }
                return new Node(new Location(null, 0, callLine, original.getEnclosingElement().toString(),
                        original.getSimpleName().toString(), "Nhiều triển khai có thể", ""), List.copyOf(children));
            }
            return direct(resolved.get(0), callLine, depth, ancestors);
        }
        Node direct(ExecutableElement method, int callLine, int depth, Set<String> ancestors) {
            if (depth > MAX_DEPTH || ++nodes > MAX_NODES) { truncated = true; return null; }
            String key = key(method);
            TreePath path = trees.getPath(method);
            String owner = simple(method.getEnclosingElement().toString());
            if (owner.isBlank()) owner = "(lớp ẩn danh)";
            String name = method.getSimpleName().toString();
            var loc = new Location(path == null ? null : file(path), path == null ? 0 : line(path),
                    callLine, owner, name + "()", path == null ? "Chưa có nguồn" : "Method", key);
            if (ancestors.contains(key)) return new Node(new Location(loc.file(), loc.line(), callLine,
                    owner, name + "()", "Gọi lặp", key), List.of());
            if (!seen.add(key)) return new Node(new Location(loc.file(), loc.line(), callLine,
                    owner, name + "()", "Đã có trong cây", key), List.of());
            if (path == null || !(path.getLeaf() instanceof MethodTree mt) || mt.getBody() == null)
                return new Node(new Location(loc.file(), loc.line(), callLine, owner, name + "()",
                        method.getModifiers().contains(Modifier.ABSTRACT) ? "Chưa rõ triển khai" : loc.kind(), key), List.of());
            Set<String> next = new HashSet<>(ancestors);
            next.add(key);
            List<Node> children = new ArrayList<>();
            // Không duyệt thân class lồng nhau như lời gọi trực tiếp. Với SwingWorker,
            // doInBackground là callback do execute() lên lịch.
            new TreePathScanner<Void, Void>() {
                @Override public Void visitClass(ClassTree cls, Void u) { return null; }
                @Override public Void visitNewClass(NewClassTree n, Void u) {
                    if (n.getClassBody() != null && n.getIdentifier().toString().contains("SwingWorker")) {
                        TreePath bodyPath = new TreePath(getCurrentPath(), n.getClassBody());
                        for (Tree member : n.getClassBody().getMembers()) {
                            if (member instanceof MethodTree m && m.getName().contentEquals("doInBackground")) {
                                TreePath mp = new TreePath(bodyPath, m);
                                Element el = trees.getElement(mp);
                                if (el instanceof ExecutableElement em) {
                                    // Callback ẩn danh thuộc method hiện tại.
                                    Node child = direct(em, line(getCurrentPath()), depth + 1, next);
                                    if (child != null) children.add(child);
                                }
                            }
                        }
                    }
                    for (ExpressionTree arg : n.getArguments()) scan(arg, u);
                    return null;
                }
                @Override public Void visitMethodInvocation(MethodInvocationTree call, Void u) {
                    Element el = trees.getElement(getCurrentPath());
                    if (el instanceof ExecutableElement callee && isProject(callee) &&
                            callee.getKind() != ElementKind.CONSTRUCTOR) {
                        Node child = callMethod(callee, getCurrentPath(), depth + 1, next);
                        if (child != null) children.add(child);
                    }
                    return super.visitMethodInvocation(call, u);
                }
                @Override public Void visitMemberReference(MemberReferenceTree ref, Void u) {
                    Element el = trees.getElement(getCurrentPath());
                    if (el instanceof ExecutableElement callee && isProject(callee)) {
                        Node child = method(callee, line(getCurrentPath()), depth + 1, next);
                        if (child != null) children.add(child);
                    }
                    return super.visitMemberReference(ref, u);
                }
                @Override public Void visitLiteral(LiteralTree literal, Void u) {
                    if (literal.getValue() instanceof String s) sql(s, getCurrentPath(), children);
                    return null;
                }
                @Override public Void visitBinary(BinaryTree binary, Void u) {
                    String constant = constantString(getCurrentPath());
                    if (constant != null && SQL.matcher(constant).find()) {
                        sql(constant, getCurrentPath(), children);
                        return null;
                    }
                    return super.visitBinary(binary, u);
                }
                @Override public Void visitMemberSelect(MemberSelectTree member, Void u) {
                    Element el = trees.getElement(getCurrentPath());
                    if (el instanceof VariableElement v && v.getConstantValue() instanceof String s)
                        sql(s, getCurrentPath(), children);
                    return super.visitMemberSelect(member, u);
                }
                @Override public Void visitIdentifier(IdentifierTree id, Void u) {
                    Element el = trees.getElement(getCurrentPath());
                    if (el instanceof VariableElement v && v.getConstantValue() instanceof String s)
                        sql(s, getCurrentPath(), children);
                    return null;
                }
            }.scan(new TreePath(path, mt.getBody()), null);
            return new Node(loc, List.copyOf(children));
        }
        String constantString(TreePath path) {
            Tree leaf = path.getLeaf();
            if (leaf instanceof LiteralTree literal && literal.getValue() instanceof String s) return s;
            if (leaf instanceof ParenthesizedTree paren)
                return constantString(new TreePath(path, paren.getExpression()));
            if (leaf instanceof BinaryTree binary && binary.getKind() == Tree.Kind.PLUS) {
                String left = constantString(new TreePath(path, binary.getLeftOperand()));
                String right = constantString(new TreePath(path, binary.getRightOperand()));
                return left == null || right == null ? null : left + right;
            }
            Element el = trees.getElement(path);
            return el instanceof VariableElement v && v.getConstantValue() instanceof String s ? s : null;
        }
        void sql(String s, TreePath path, List<Node> children) {
            if (!SQL.matcher(s).find() || nodes >= MAX_NODES) return;
            String position = file(path) + ":" + trees.getSourcePositions()
                    .getStartPosition(path.getCompilationUnit(), path.getLeaf());
            if (!sqlLocations.add(position)) return;
            nodes++;
            String text = s.replaceAll("\\s+", " ").trim();
            children.add(new Node(new Location(file(path), line(path), 0, "", text, "SQL", text), List.of()));
        }
    }

    /** Hiển thị kết quả không chặn luồng giao diện trong lúc phân tích. */
    public static void show(Window owner, DevUiInspector.InspectionResult selection) {
        JDialog dialog = new JDialog(owner, "Cây xử lý đến Database", Dialog.ModalityType.MODELESS);
        JLabel status = new JLabel("Đang chờ hoặc phân tích mã nguồn…");
        JTree tree = new JTree(new DefaultMutableTreeNode("Đang tải…"));
        JTextArea details = new JTextArea(5, 60);
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        JButton open = new JButton("Xem dòng code");
        open.setEnabled(false);
        JButton jump = new JButton("Đến nhánh đã mở");
        jump.setEnabled(false);
        jump.addActionListener(e -> {
            Object selected = tree.getLastSelectedPathComponent();
            if (!(selected instanceof DefaultMutableTreeNode current) ||
                    !(current.getUserObject() instanceof Location ref)) return;
            var root = (DefaultMutableTreeNode) tree.getModel().getRoot();
            var nodes = root.depthFirstEnumeration();
            while (nodes.hasMoreElements()) {
                var node = (DefaultMutableTreeNode) nodes.nextElement();
                if (node != current && node.getUserObject() instanceof Location loc &&
                        loc.detail().equals(ref.detail()) && !loc.kind().equals("Đã có trong cây") &&
                        !loc.kind().equals("Gọi lặp")) {
                    var path = new javax.swing.tree.TreePath(node.getPath());
                    tree.setSelectionPath(path);
                    tree.scrollPathToVisible(path);
                    return;
                }
            }
        });
        open.addActionListener(e -> {
            Object selected = tree.getLastSelectedPathComponent();
            if (selected instanceof DefaultMutableTreeNode n && n.getUserObject() instanceof Location loc)
                showSource(dialog, loc);
        });
        tree.setCellRenderer(new DefaultTreeCellRenderer());
        tree.addTreeSelectionListener(e -> {
            Object selected = tree.getLastSelectedPathComponent();
            jump.setEnabled(false);
            open.setEnabled(selected instanceof DefaultMutableTreeNode n &&
                    n.getUserObject() instanceof Location loc && loc.file() != null);
            if (selected instanceof DefaultMutableTreeNode n && n.getUserObject() instanceof Location loc) {
                jump.setEnabled(loc.kind().equals("Đã có trong cây") || loc.kind().equals("Gọi lặp"));
                details.setText(loc.kind() + " · " + loc.className() + "." + loc.method() +
                        "\nFile: " + (loc.file() == null ? "Chưa xác định" : loc.file() + ":" + loc.line()) +
                        (loc.callLine() > 0 ? "\nDòng gọi trong mục cha: " + loc.callLine() : "") +
                        (loc.detail().isEmpty() ? "" : "\n" + loc.detail()));
                details.setCaretPosition(0);
            }
        });
        tree.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && open.isEnabled()) open.doClick();
            }
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.add(jump);
        footer.add(open);
        JButton close = new JButton("Đóng");
        close.addActionListener(e -> dialog.dispose());
        footer.add(close);
        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(status, BorderLayout.NORTH);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tree), new JScrollPane(details));
        split.setResizeWeight(0.8);
        content.add(split, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.setSize(950, 620);
        dialog.setLocationRelativeTo(owner);
        SwingWorker<Result, Void> worker = new SwingWorker<>() {
            @Override protected Result doInBackground() throws Exception {
                ANALYSIS_SLOT.acquire();
                try { return trace(selection); }
                finally { ANALYSIS_SLOT.release(); }
            }
            @Override protected void done() {
                if (!dialog.isDisplayable()) return;
                try {
                    Result result = get();
                    tree.setModel(new javax.swing.tree.DefaultTreeModel(treeNode(result.root())));
                    status.setText(result.uniqueMethods() + " method duy nhất" +
                            (result.truncated() ? " · Đã giới hạn độ sâu/số mục" : "") + " · " + result.message());
                    tree.expandRow(0);
                } catch (Exception ex) {
                    status.setText("Không phân tích được: " + ex.getMessage());
                }
            }
        };
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { worker.cancel(true); }
        });
        dialog.setVisible(true);
        worker.execute();
    }

    private static DefaultMutableTreeNode treeNode(Node node) {
        var result = new DefaultMutableTreeNode(node.location());
        for (Node child : node.children()) result.add(treeNode(child));
        return result;
    }

    private static void showSource(Window owner, Location loc) {
        if (loc.file() == null) return;
        try {
            List<String> lines = Files.readAllLines(loc.file(), StandardCharsets.UTF_8);
            StringBuilder text = new StringBuilder();
            int offset = 0;
            for (int i = 0; i < lines.size(); i++) {
                if (i + 1 == loc.line()) offset = text.length();
                text.append(String.format("%5d  %s%n", i + 1, lines.get(i)));
            }
            JTextArea area = new JTextArea(text.toString());
            area.setEditable(false);
            area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            area.setCaretPosition(offset);
            int end = area.getLineEndOffset(area.getLineOfOffset(offset));
            area.getHighlighter().addHighlight(offset, end, new DefaultHighlighter.DefaultHighlightPainter(new Color(255, 232, 150)));
            JDialog dialog = new JDialog(owner, loc.file().getFileName() + ":" + loc.line(), Dialog.ModalityType.MODELESS);
            JPanel panel = new JPanel(new BorderLayout());
            panel.add(new JScrollPane(area), BorderLayout.CENTER);
            JButton copy = new JButton("Copy đường dẫn:dòng");
            copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(loc.file() + ":" + loc.line()), null));
            panel.add(copy, BorderLayout.SOUTH);
            dialog.setContentPane(panel);
            dialog.setSize(960, 650);
            dialog.setLocationRelativeTo(owner);
            dialog.setVisible(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(owner, "Không mở được file: " + ex.getMessage());
        }
    }
}
