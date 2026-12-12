/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package dao;

import config.DBConnection;
import model.CartItem;

import java.sql.*;
import java.util.List;
/**
 *
 * @author User
 */

public class SaleDAO {

    public String checkout(
            int userId,
            List<CartItem> cart,
            double subtotal,
            double discount,
            double tax,
            double payment) throws SQLException {

        if (cart == null || cart.isEmpty()) {

            throw new IllegalArgumentException(
                "Cart is empty."
            );
        }

        double grandTotal =
            subtotal - discount + tax;

        if (discount < 0 || tax < 0) {

            throw new IllegalArgumentException(
                "Discount and tax cannot be negative."
            );
        }

        if (grandTotal < 0) {

            throw new IllegalArgumentException(
                "Invalid grand total."
            );
        }

        if (payment < grandTotal) {

            throw new IllegalArgumentException(
                "Payment is insufficient."
            );
        }

        String receipt =
            "R" + System.currentTimeMillis();

        String saleSql =
            "INSERT INTO sales(" +
            "receipt_no,user_id,subtotal,discount,tax," +
            "grand_total,payment,change_amount) " +
            "VALUES(?,?,?,?,?,?,?,?)";

        String itemSql =
            "INSERT INTO sale_items(" +
            "sale_id,product_id,quantity,unit_price,line_total) " +
            "VALUES(?,?,?,?,?)";

        String stockSql =
            "UPDATE products SET stock=stock-? " +
            "WHERE product_id=? AND stock>=?";

        try (Connection con = DBConnection.getConnection()) {

            con.setAutoCommit(false);

            try (
                PreparedStatement sale =
                    con.prepareStatement(
                        saleSql,
                        Statement.RETURN_GENERATED_KEYS
                    );

                PreparedStatement item =
                    con.prepareStatement(itemSql);

                PreparedStatement stock =
                    con.prepareStatement(stockSql)
            ) {

                // INSERT SALE

                sale.setString(1, receipt);
                sale.setInt(2, userId);
                sale.setDouble(3, subtotal);
                sale.setDouble(4, discount);
                sale.setDouble(5, tax);
                sale.setDouble(6, grandTotal);
                sale.setDouble(7, payment);
                sale.setDouble(8, payment - grandTotal);

                sale.executeUpdate();

                // GET GENERATED SALE ID

                int saleId;

                try (
                    ResultSet keys = sale.getGeneratedKeys()
                ) {

                    if (!keys.next()) {
                        throw new SQLException(
                            "Could not retrieve sale ID."
                        );
                    }

                    saleId = keys.getInt(1);
                }

                // INSERT ITEMS AND UPDATE STOCK

                for (CartItem ci : cart) {

                    int quantity = ci.getQuantity();

                    if (quantity <= 0) {
                        throw new SQLException(
                            "Invalid product quantity."
                        );
                    }

                    item.setInt(1, saleId);

                    item.setInt(
                        2,
                        ci.getProduct().getProductId()
                    );

                    item.setInt(3, quantity);

                    item.setDouble(
                        4,
                        ci.getProduct().getPrice()
                    );

                    item.setDouble(
                        5,
                        ci.getLineTotal()
                    );

                    item.addBatch();

                    stock.setInt(1, quantity);

                    stock.setInt(
                        2,
                        ci.getProduct().getProductId()
                    );

                    stock.setInt(3, quantity);

                    if (stock.executeUpdate() != 1) {

                        throw new SQLException(
                            "Stock changed or is insufficient."
                        );
                    }
                }

                item.executeBatch();

                // SAVE TRANSACTION

                con.commit();

                return receipt;

            } catch (SQLException | RuntimeException ex) {

                con.rollback();

                throw ex;

            } finally {

                con.setAutoCommit(true);
            }
        }
    }
}

