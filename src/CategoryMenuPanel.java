import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;

public class CategoryMenuPanel extends JPanel {
    private JLabel activeSubLabel = null;
    private final BiConsumer<String, String> onCategorySelected;

    public static final Map<String, List<String>> CATEGORY_TREE = new LinkedHashMap<>();
    static {
        CATEGORY_TREE.put("ALL PRODUCTS", Collections.emptyList());
        CATEGORY_TREE.put("FLASH PROMOTIONS", Collections.emptyList());
        CATEGORY_TREE.put("MEAT, FISH, EGGS & SEAFOOD", Arrays.asList("Pork", "Beef", "Chicken & Duck", "Fish & Seafood", "Eggs"));
        CATEGORY_TREE.put("VEGETABLES, MUSHROOMS & FRUITS", Arrays.asList("Leafy Greens", "Roots & Gourds", "Mushrooms", "Fresh Fruits"));
        CATEGORY_TREE.put("OILS, SAUCES & SPICES", Arrays.asList("Cooking Oil", "Fish Sauce", "Soy Sauce", "Sugar", "Seasoning Powder"));
        CATEGORY_TREE.put("RICE, FLOUR & DRY GOODS", Arrays.asList("Rice", "Flour", "Beans & Dry Foods"));
        CATEGORY_TREE.put("NOODLES, PORRIDGE & PHO", Arrays.asList("Instant Noodles", "Pho & Vermicelli", "Instant Porridge"));
        CATEGORY_TREE.put("DAIRY & MILK", Arrays.asList("Fresh Milk", "Plant-Based Milk", "Condensed Milk"));
        CATEGORY_TREE.put("ICE CREAM & YOGURT", Arrays.asList("Ice Cream", "Drinking Yogurt", "Spoon Yogurt"));
        CATEGORY_TREE.put("CHILLED & FROZEN FOODS", Arrays.asList("Sausages & Cold Cuts", "Frozen Dumplings", "Ready-to-Cook"));
        CATEGORY_TREE.put("BEVERAGES & SOFT DRINKS", Arrays.asList("Beer & Cider", "Soft Drinks", "Mineral Water"));
        CATEGORY_TREE.put("COFFEE, TEA & CEREALS", Arrays.asList("Instant Coffee", "Green Tea", "Nutritious Cereals"));
        CATEGORY_TREE.put("SNACKS & CONFECTIONERY", Arrays.asList("Biscuits & Cakes", "Candies & Chocolate", "Potato Chips"));
    }

    public CategoryMenuPanel(BiConsumer<String, String> onCategorySelected) {
        this.onCategorySelected = onCategorySelected;
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(270, 700));
        setBackground(Color.WHITE);
        setBorder(new MatteBorder(0, 0, 0, 1, new Color(218, 223, 228)));

        // Header xanh đậm giống ảnh 3
        JPanel menuHeader = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 11));
        menuHeader.setBackground(new Color(0, 102, 48));
        menuHeader.setPreferredSize(new Dimension(270, 44));
        JLabel lblMenuTitle = new JLabel("☰   PRODUCT CATEGORIES");
        lblMenuTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblMenuTitle.setForeground(Color.WHITE);
        menuHeader.add(lblMenuTitle);
        add(menuHeader, BorderLayout.NORTH);

        JPanel listContainer = new JPanel();
        listContainer.setLayout(new BoxLayout(listContainer, BoxLayout.Y_AXIS));
        listContainer.setBackground(Color.WHITE);

        for (Map.Entry<String, List<String>> entry : CATEGORY_TREE.entrySet()) {
            String mainCat = entry.getKey();
            listContainer.add(createAccordionGroup(mainCat, entry.getValue(), "FLASH PROMOTIONS".equals(mainCat), "ALL PRODUCTS".equals(mainCat)));
        }

        JScrollPane menuScroll = new JScrollPane(listContainer);
        menuScroll.setBorder(null);
        menuScroll.getVerticalScrollBar().setUnitIncrement(14);
        menuScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(menuScroll, BorderLayout.CENTER);
    }

    private JPanel createAccordionGroup(String mainCat, List<String> subCats, boolean isPromo, boolean isAll) {
        JPanel groupPanel = new JPanel();
        groupPanel.setLayout(new BoxLayout(groupPanel, BoxLayout.Y_AXIS));
        groupPanel.setBackground(Color.WHITE);

        JPanel headerItem = new JPanel(new BorderLayout());
        headerItem.setMaximumSize(new Dimension(270, 40));
        headerItem.setPreferredSize(new Dimension(270, 40));
        headerItem.setBackground(Color.WHITE);
        headerItem.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(236, 239, 242)),
                new EmptyBorder(0, 14, 0, 14)));
        headerItem.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel lblText = new JLabel();
        lblText.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblText.setForeground(new Color(28, 38, 50));
        JLabel lblArrow = new JLabel("⌄");
        lblArrow.setForeground(new Color(120, 130, 140));
        lblArrow.setFont(new Font("Segoe UI", Font.BOLD, 14));

        if (isPromo) {
            lblText.setText("<html><span style='background-color:#E51937; color:white; padding:2px 6px; font-weight:bold;'>%</span>&nbsp;&nbsp;<b style='color:#1C2632;'>" + mainCat + "</b></html>");
        } else if (isAll) {
            lblText.setForeground(new Color(0, 136, 72));
            lblText.setText("★  " + mainCat);
        } else {
            lblText.setText(mainCat);
            headerItem.add(lblArrow, BorderLayout.EAST);
        }
        headerItem.add(lblText, BorderLayout.CENTER);

        JPanel subContainer = new JPanel();
        subContainer.setLayout(new BoxLayout(subContainer, BoxLayout.Y_AXIS));
        subContainer.setBackground(new Color(248, 250, 252));
        subContainer.setVisible(false);

        for (String subName : subCats) {
            JPanel subItem = new JPanel(new BorderLayout());
            subItem.setMaximumSize(new Dimension(270, 32));
            subItem.setPreferredSize(new Dimension(270, 32));
            subItem.setBackground(new Color(248, 250, 252));
            subItem.setBorder(new EmptyBorder(0, 24, 0, 14));
            subItem.setCursor(new Cursor(Cursor.HAND_CURSOR));

            JLabel lblSub = new JLabel("•  " + subName);
            lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lblSub.setForeground(new Color(60, 70, 80));
            subItem.add(lblSub, BorderLayout.CENTER);

            subItem.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (activeSubLabel != null) activeSubLabel.setForeground(new Color(60, 70, 80));
                    activeSubLabel = lblSub;
                    lblSub.setForeground(new Color(0, 136, 72));
                    onCategorySelected.accept(mainCat, subName);
                }
            });
            subContainer.add(subItem);
        }

        headerItem.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { headerItem.setBackground(new Color(242, 249, 245)); }
            @Override
            public void mouseExited(MouseEvent e) { headerItem.setBackground(Color.WHITE); }
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!subCats.isEmpty()) {
                    subContainer.setVisible(!subContainer.isVisible());
                    lblArrow.setText(subContainer.isVisible() ? "^" : "⌄");
                    groupPanel.revalidate();
                }
                onCategorySelected.accept(isAll ? "ALL" : mainCat, null);
            }
        });

        groupPanel.add(headerItem);
        if (!subCats.isEmpty()) groupPanel.add(subContainer);
        return groupPanel;
    }
}