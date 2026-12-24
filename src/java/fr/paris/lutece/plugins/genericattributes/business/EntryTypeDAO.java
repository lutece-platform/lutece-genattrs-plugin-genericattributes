/*
 * Copyright (c) 2002-2022, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.genericattributes.business;

import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.util.AppException;
import fr.paris.lutece.util.sql.DAOUtil;
import fr.paris.lutece.util.sql.ITransactionSynchronizationManager;
import fr.paris.lutece.util.sql.TransactionManager;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.spi.CDI;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * class EntryTypeDAO
 *
 */
@ApplicationScoped
public class EntryTypeDAO implements IEntryTypeDAO
{
    private static final String SQL_QUERY_ORDER_BY = " order by display_order ASC ";
    private static final String SQL_QUERY_SELECT_ALL = "SELECT id_type,title,is_group,is_comment,class_name,icon_name,is_mylutece_user,plugin,display_order,inactive,"
            + "id_type_parent,regex_pattern,regex_error_message FROM genatt_entry_type ";
    private static final String SQL_QUERY_FIND_BY_PRIMARY_KEY = SQL_QUERY_SELECT_ALL + " WHERE id_type=?";
    private static final String SQL_QUERY_SELECT = SQL_QUERY_SELECT_ALL + " WHERE plugin = ? " + SQL_QUERY_ORDER_BY;
    private static final String SQL_QUERY_UPDATE = "UPDATE genatt_entry_type SET title = ?,is_group = ?,is_comment = ?,class_name = ?,icon_name = ?,is_mylutece_user = ?,plugin = ?,display_order = ?,inactive = ?,"
            + "id_type_parent = ?,regex_pattern = ?,regex_error_message = ? WHERE id_type = ? ";
    private static final String SQL_QUERY_INSERT = "INSERT INTO genatt_entry_type ( title,is_group,is_comment,class_name,icon_name,is_mylutece_user,plugin,display_order,inactive,"
            + "id_type_parent,regex_pattern,regex_error_message ) VALUES ( ?,?,?,?,?,?,?,?,?,?,?,? ) ";
    private static final String SQL_QUERY_INSERT_WITH_ID = "INSERT INTO genatt_entry_type ( title,is_group,is_comment,class_name,icon_name,is_mylutece_user,plugin,display_order,inactive,"
            + "id_type_parent,regex_pattern,regex_error_message,id_type ) VALUES ( ?,?,?,?,?,?,?,?,?,?,?,?,? ) ";
    private static final String SQL_QUERY_MAX_ID = "SELECT MAX(id_type) FROM genatt_entry_type ";
    private static final String SQL_QUERY_DELETE = "DELETE FROM genatt_entry_type WHERE id_type = ? ";

    /**
     * The plugins insert their entry types with fixed ids, and may add new ones in a later upgrade script: the derived entry types get ids from this
     * value on, out of the range those scripts use.
     */
    public static final int DERIVED_ENTRY_TYPE_MIN_ID = 1000;
    private static final String SQL_QUERY_MAX_ORDER = "SELECT MAX(display_order) FROM genatt_entry_type WHERE plugin = ? ";
    private static final String SQL_QUERY_COUNT_ENTRIES = "SELECT COUNT(id_entry) FROM genatt_entry WHERE id_type = ? ";
    private static final String SQL_QUERY_COUNT_CHILDREN = "SELECT COUNT(id_type) FROM genatt_entry_type WHERE id_type_parent = ? ";
    private static final int MAX_INSERT_DERIVED_ATTEMPTS = 20;
    private static final String SQL_STATE_INTEGRITY_CONSTRAINT_VIOLATION = "23";

    /**
     * {@inheritDoc}
     */
    @Override
    public EntryType load( int idKey, Plugin plugin )
    {
        EntryType entryType = null;
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_FIND_BY_PRIMARY_KEY, plugin ) )
        {
            daoUtil.setInt( 1, idKey );
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                entryType = dataToObject( daoUtil );
            }
        }
        return entryType;
    }

    @Override
    public List<EntryType> selectAll( Plugin plugin )
    {
        List<EntryType> listEntryType = new ArrayList<>( );
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT_ALL + SQL_QUERY_ORDER_BY, plugin ) )
        {
            daoUtil.executeQuery( );

            while ( daoUtil.next( ) )
            {
                EntryType entryType = dataToObject( daoUtil );
                listEntryType.add( entryType );
            }
        }
        return listEntryType;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<EntryType> select( String strPlugin, Plugin plugin )
    {
        List<EntryType> listEntryType = new ArrayList<>( );
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_SELECT, plugin ) )
        {
            daoUtil.setString( 1, strPlugin );
            daoUtil.executeQuery( );

            while ( daoUtil.next( ) )
            {
                EntryType entryType = dataToObject( daoUtil );
                listEntryType.add( entryType );
            }

        }

        return listEntryType;
    }

    private EntryType dataToObject( DAOUtil daoUtil )
    {
        int index = 0;
        EntryType entryType = new EntryType( );
        entryType.setIdType( daoUtil.getInt( ++index ) );
        entryType.setTitle( daoUtil.getString( ++index ) );
        entryType.setGroup( daoUtil.getBoolean( ++index ) );
        entryType.setComment( daoUtil.getBoolean( ++index ) );
        entryType.setBeanName( daoUtil.getString( ++index ) );
        entryType.setIconName( daoUtil.getString( ++index ) );
        entryType.setMyLuteceUser( daoUtil.getBoolean( ++index ) );
        entryType.setPlugin( daoUtil.getString( ++index ) );
        entryType.setOrder( daoUtil.getInt( ++index ) );
        entryType.setInactive( daoUtil.getBoolean( ++index ) );
        entryType.setIdTypeParent( daoUtil.getInt( ++index ) );
        entryType.setRegexPattern( daoUtil.getString( ++index ) );
        entryType.setRegexErrorMessage( daoUtil.getString( ++index ) );

        return entryType;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void insert( EntryType entryType, Plugin plugin )
    {
        if ( entryType.isDerived( ) )
        {
            insertDerived( entryType, plugin );
            return;
        }

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT, Statement.RETURN_GENERATED_KEYS, plugin ) )
        {
            setValues( daoUtil, entryType );
            daoUtil.executeUpdate( );

            if ( daoUtil.nextGeneratedKey( ) )
            {
                entryType.setIdType( daoUtil.getGeneratedKeyInt( 1 ) );
            }
        }
    }

    /**
     * Inserts a derived entry type, with the identifier MAX( id_type ) + 1, at least {@link #DERIVED_ENTRY_TYPE_MIN_ID}. Two derived entry types
     * created at the same time can compute the same identifier: the second insertion then violates the primary key, nothing is written, and the
     * identifier is computed again from the entry types now stored, a bounded number of times. Any other error (or a violation not caused by an
     * entry type stored under that identifier) is thrown at once.
     * <p>
     * Inside a transaction (a Lutece transaction or a container managed one, as in the import of a form), the insertion is tried once: on
     * PostgreSQL a failed statement aborts the whole transaction, so a second attempt could not run there. The violation is then thrown, the
     * caller's transaction is rolled back, and the operation can be run again.
     * </p>
     *
     * @param entryType
     *            the derived entry type, which gets its identifier
     * @param plugin
     *            the plugin
     */
    private void insertDerived( EntryType entryType, Plugin plugin )
    {
        int nMaxAttempts = isInTransaction( plugin ) ? 1 : MAX_INSERT_DERIVED_ATTEMPTS;

        for ( int nAttempt = 1;; nAttempt++ )
        {
            int nIdType = newDerivedPrimaryKey( plugin );

            try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_INSERT_WITH_ID, plugin ) )
            {
                int index = setValues( daoUtil, entryType );
                daoUtil.setInt( ++index, nIdType );
                daoUtil.executeUpdate( );
            }
            catch( AppException e )
            {
                // retried only when the identifier was taken by a concurrent creation
                if ( nAttempt >= nMaxAttempts || !isIntegrityConstraintViolation( e ) || load( nIdType, plugin ) == null )
                {
                    throw e;
                }

                continue;
            }

            entryType.setIdType( nIdType );

            return;
        }
    }

    /**
     * Computes the identifier of a new derived entry type: MAX( id_type ) + 1, at least {@link #DERIVED_ENTRY_TYPE_MIN_ID}
     *
     * @param plugin
     *            the plugin
     * @return the identifier
     */
    private int newDerivedPrimaryKey( Plugin plugin )
    {
        int nIdType = DERIVED_ENTRY_TYPE_MIN_ID;

        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_MAX_ID, plugin ) )
        {
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                nIdType = Math.max( nIdType, daoUtil.getInt( 1 ) + 1 );
            }
        }

        return nIdType;
    }

    /**
     * Tells whether the statements of the plugin run inside a transaction, as {@link DAOUtil} decides it: a Lutece transaction of the plugin, or an
     * active transaction managed by the container
     *
     * @param plugin
     *            the plugin
     * @return true inside a transaction
     */
    private static boolean isInTransaction( Plugin plugin )
    {
        if ( TransactionManager.getCurrentTransaction( plugin ) != null )
        {
            return true;
        }

        return CDI.current( ).select( ITransactionSynchronizationManager.class ).stream( )
                .anyMatch( ITransactionSynchronizationManager::isSynchronizationActive );
    }

    /**
     * Tells whether an error is an integrity constraint violation (duplicate key...), in a portable way: the JDBC
     * {@link SQLIntegrityConstraintViolationException} (MariaDB, MySQL, HSQLDB) or the SQL standard SQLState class 23 (PostgreSQL), in the error or
     * its causes
     *
     * @param e
     *            the error
     * @return true for an integrity constraint violation
     */
    private static boolean isIntegrityConstraintViolation( Throwable e )
    {
        for ( Throwable cause = e; cause != null; cause = ( cause.getCause( ) == cause ) ? null : cause.getCause( ) )
        {
            if ( cause instanceof SQLIntegrityConstraintViolationException )
            {
                return true;
            }

            if ( cause instanceof SQLException )
            {
                String strSqlState = ( (SQLException) cause ).getSQLState( );

                if ( strSqlState != null && strSqlState.startsWith( SQL_STATE_INTEGRITY_CONSTRAINT_VIOLATION ) )
                {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public void store( EntryType entryType, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_UPDATE, plugin ) )
        {
            int index = setValues( daoUtil, entryType );

            daoUtil.setInt( ++index, entryType.getIdType( ) );

            daoUtil.executeUpdate( );
        }

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void delete( int nIdType, Plugin plugin )
    {
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_DELETE, plugin ) )
        {
            daoUtil.setInt( 1, nIdType );
            daoUtil.executeUpdate( );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int selectMaxOrder( String strPlugin, Plugin plugin )
    {
        int nMaxOrder = 0;
        try ( DAOUtil daoUtil = new DAOUtil( SQL_QUERY_MAX_ORDER, plugin ) )
        {
            daoUtil.setString( 1, strPlugin );
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                nMaxOrder = daoUtil.getInt( 1 );
            }
        }
        return nMaxOrder;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int countEntries( int nIdType, Plugin plugin )
    {
        return count( SQL_QUERY_COUNT_ENTRIES, nIdType, plugin );
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int countDerivedEntryTypes( int nIdType, Plugin plugin )
    {
        return count( SQL_QUERY_COUNT_CHILDREN, nIdType, plugin );
    }

    private int count( String strQuery, int nIdType, Plugin plugin )
    {
        int nCount = 0;
        try ( DAOUtil daoUtil = new DAOUtil( strQuery, plugin ) )
        {
            daoUtil.setInt( 1, nIdType );
            daoUtil.executeQuery( );

            if ( daoUtil.next( ) )
            {
                nCount = daoUtil.getInt( 1 );
            }
        }
        return nCount;
    }

    private int setValues( DAOUtil daoUtil, EntryType entryType )
    {
        int index = 0;
        daoUtil.setString( ++index, entryType.getTitle( ) );
        daoUtil.setBoolean( ++index, entryType.getGroup( ) );
        daoUtil.setBoolean( ++index, entryType.getComment( ) );
        daoUtil.setString( ++index, entryType.getBeanName( ) );
        daoUtil.setString( ++index, entryType.getIconName( ) );
        daoUtil.setBoolean( ++index, entryType.getMyLuteceUser( ) );
        daoUtil.setString( ++index, entryType.getPlugin( ) );
        daoUtil.setInt( ++index, entryType.getOrder( ) );
        daoUtil.setBoolean( ++index, entryType.isInactive( ) );

        if ( entryType.isDerived( ) )
        {
            daoUtil.setInt( ++index, entryType.getIdTypeParent( ) );
        }
        else
        {
            daoUtil.setIntNull( ++index );
        }

        daoUtil.setString( ++index, entryType.getRegexPattern( ) );
        daoUtil.setString( ++index, entryType.getRegexErrorMessage( ) );

        return index;
    }
}
