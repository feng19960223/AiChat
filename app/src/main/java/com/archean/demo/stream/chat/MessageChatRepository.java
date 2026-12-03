package com.archean.demo.stream.chat;

/**
 * 本地模拟 SSE：不访问网络，按小段把 Markdown 回推给界面。
 */
public final class MessageChatRepository {
    public static final int MODE_CREATE = 3;
    public static final int MODE_UPDATE = 2;
    public static final int MODE_END = 1;

    private static final int CHUNK_SIZE = 3;
    private static final long CHUNK_DELAY_MS = 36L;

    private MessageChatRepository() {
    }

    public interface ChatStreamListener {
        void onSuccess(ResponseNode node);

        void onFailure(Throwable throwable);
    }

    public static class ResponseNode {
        public final int mode;
        public final String message;

        public ResponseNode(int mode, String message) {
            this.mode = mode;
            this.message = message;
        }
    }

    /**
     * 模拟一次流式请求。回调发生在调用线程上。
     */
    public static void mockSse(String question, ChatStreamListener listener) {
        try {
            String answer = buildAnswer(question);
            StringBuilder shown = new StringBuilder();
            boolean created = false;
            int index = 0;
            while (index < answer.length()) {
                if (Thread.currentThread().isInterrupted()) {
                    return;
                }
                int end = nextChunkEnd(answer, index);
                shown.append(answer, index, end);
                index = end;
                if (!created) {
                    listener.onSuccess(new ResponseNode(MODE_CREATE, shown.toString()));
                    created = true;
                } else {
                    listener.onSuccess(new ResponseNode(MODE_UPDATE, shown.toString()));
                }
                Thread.sleep(CHUNK_DELAY_MS);
            }
            listener.onSuccess(new ResponseNode(MODE_END, shown.toString()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable throwable) {
            listener.onFailure(throwable);
        }
    }

    private static int nextChunkEnd(String text, int start) {
        int end = Math.min(start + CHUNK_SIZE, text.length());
        while (end < text.length() && Character.isHighSurrogate(text.charAt(end - 1))) {
            end++;
        }
        return end;
    }

    /**
     * 固定带上公式、表格、HTML 颜色和其他常见格式，并把用户问题写进回复。
     */
    static String buildAnswer(String question) {
        String q = question == null ? "" : question.trim();
        if (q.isEmpty()) {
            q = "（空问题）";
        }
        return "你问的是：" + q + "\n\n"
                + "# 阅读排版\n\n"
                + "这是第一段正文。中文和 English 混排时保持自然换行，行高拉开，段落之间留出空隙。表情也可以直接写在句子里 ✨。\n\n"
                + "第二段用来看 **粗体**、*斜体*、~~删除线~~ 和 [示例链接](https://example.com)。行内代码是 `const user = \"AI\"`，后面的字还在同一段里。\n\n"
                + "## 图片\n\n"
                + "Markdown：\n\n"
                + "![封面](https://filecdn.minimax.chat/public/h3-image-cover-1794323228475.jpg)\n\n"
                + "HTML：\n\n"
                + "<img src=\"https://filecdn.minimax.chat/public/h3-image-cover-1794323228475.jpg\" alt=\"封面\" width=\"100%\" />\n\n"
                + "函数 $$f(x)=x^{2}+1$$ 是一个二次函数。能量 $$E=mc^{2}$$ 和分数 $$\\frac{1}{2}x_{i}^{2}$$ 嵌在同一句中文里。\n\n"
                + "## 二级标题\n\n"
                + "### 三级标题\n\n"
                + "#### 四级标题\n\n"
                + "##### 五级标题\n\n"
                + "###### 六级标题\n\n"
                + "标题下面回到正文。下面每条独立公式单独成段，超宽的多项式只在公式区域内横向滚动。\n\n"
                + "分数：\n\n"
                + "$$\\frac{a+b}{c+d}$$\n\n"
                + "多行公式：\n\n"
                + "$$\\begin{aligned}a+b&=c\\\\x+y&=z\\end{aligned}$$\n\n"
                + "超长公式：\n\n"
                + "$$\\frac{\\partial^{2} f}{\\partial x^{2}}+\\frac{\\partial^{2} f}{\\partial y^{2}}+\\frac{\\partial^{2} f}{\\partial z^{2}}=0$$\n\n"
                + "无穷积分：\n\n"
                + "$$\n"
                + "\\int_{0}^{\\infty} e^{-x^{2}}\\,dx = \\frac{\\sqrt{\\pi}}{2}\n"
                + "$$\n\n"
                + "宽公式：\n\n"
                + "$$\\frac{" + polynomial("b", 16) + "}{1+\\sum_{k=1}^{8}k^{2}}+" + polynomial("c", 12) + "$$\n\n"
                + "## 列表\n\n"
                + "- 无序第一项\n"
                + "- 无序第二项\n"
                + "  - 嵌套项 A\n"
                + "  - 嵌套项 B\n"
                + "- 无序第三项\n\n"
                + "1. 有序第一步\n"
                + "2. 有序第二步\n"
                + "3. 有序第三步\n\n"
                + "- [ ] 未完成任务\n"
                + "- [x] 已完成任务\n\n"
                + "> 这是一段引用。它应该比正文浅一点，左边留一条细的强调色，不要做成厚重卡片。\n\n"
                + "---\n\n"
                + "## 代码\n\n"
                + "```java\n"
                + "public int sum(int n) {\n"
                + "    int total = 0;\n"
                + "    for (int i = 1; i <= n; i++) {\n"
                + "        total += i;\n"
                + "    }\n"
                + "    return total;\n"
                + "}\n"
                + "```\n\n"
                + "```kotlin\n"
                + "fun greet(name: String): String {\n"
                + "    return \"Hello, $name\"\n"
                + "}\n"
                + "```\n\n"
                + "```javascript\n"
                + "function area(r) {\n"
                + "    const pi = 3.14159;\n"
                + "    return pi * r * r;\n"
                + "}\n"
                + "```\n\n"
                + "## 表格\n\n"
                + "| 语言 | 类型 | 年份 | 适合 |\n"
                + "| --- | --- | --- | --- |\n"
                + "| Java | 静态 | 1995 | 服务端和 Android |\n"
                + "| Kotlin | 静态 | 2011 | Android 和后端 |\n"
                + "| JavaScript | 动态 | 1995 | 浏览器和 Node |\n"
                + "| Python | 动态 | 1991 | 脚本和数据 |\n\n"
                + "## HTML\n\n"
                + "颜色：<span style=\"color:#c0392b\">红色</span>、"
                + "<span style=\"color:#2980b9\">蓝色</span>、"
                + "<font color=\"#27ae60\">绿色</font>。\n\n"
                + "水是 H<sub>2</sub>O，平方是 x<sup>2</sup>。\n\n";
    }

    /** 拼一条横向很长的多项式，用来看公式超出气泡后怎么排。 */
    private static String polynomial(String name, int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 1; i <= count; i++) {
            if (i > 1) {
                builder.append('+');
            }
            builder.append(name).append("_{").append(i).append("}x^{").append(i).append('}');
        }
        return builder.toString();
    }
}
