package work.slhaf.pojo;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Setter
@Getter
public class OCRDataInfo {

    /**
     * algo_version
     */
    private String algo_version;
    /**
     * 文字内容-段落
     */
    private String content;
    /**
     * height
     */
    private int height;
    /**
     * orgHeight
     */
    private int orgHeight;
    /**
     * orgWidth
     */
    private int orgWidth;
    /**
     * prism_version
     */
    private String prism_version;
    /**
     * prism_wnum
     */
    private int prism_wnum;
    /**
     * prism_wordsInfo
     */
    private List<PrismWordsInfoBean> prism_wordsInfo;
    /**
     * width
     */
    private int width;

    public static class PrismWordsInfoBean {
        /**
         * angle
         */
        private int angle;
        /**
         * direction
         */
        private int direction;
        /**
         * height
         */
        private int height;
        /**
         * pos
         */
        private List<PosBean> pos;
        /**
         * prob
         */
        private int prob;
        /**
         * width
         */
        private int width;
        /**
         * 文字内容-行
         */
        private String word;
        /**
         * x
         */
        private int x;
        /**
         * y
         */
        private int y;

        public int getAngle() {
            return angle;
        }

        public void setAngle(int angle) {
            this.angle = angle;
        }

        public int getDirection() {
            return direction;
        }

        public void setDirection(int direction) {
            this.direction = direction;
        }

        public int getHeight() {
            return height;
        }

        public void setHeight(int height) {
            this.height = height;
        }

        public List<PosBean> getPos() {
            return pos;
        }

        public void setPos(List<PosBean> pos) {
            this.pos = pos;
        }

        public int getProb() {
            return prob;
        }

        public void setProb(int prob) {
            this.prob = prob;
        }

        public int getWidth() {
            return width;
        }

        public void setWidth(int width) {
            this.width = width;
        }

        public String getWord() {
            return word;
        }

        public void setWord(String word) {
            this.word = word;
        }

        public int getX() {
            return x;
        }

        public void setX(int x) {
            this.x = x;
        }

        public int getY() {
            return y;
        }

        public void setY(int y) {
            this.y = y;
        }

        public static class PosBean {
            /**
             * x
             */
            private int x;
            /**
             * y
             */
            private int y;

            public int getX() {
                return x;
            }

            public void setX(int x) {
                this.x = x;
            }

            public int getY() {
                return y;
            }

            public void setY(int y) {
                this.y = y;
            }
        }
    }
}
