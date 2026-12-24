/*
 * Copyright (c) 2002-2026, City of Paris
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.genericattributes.service.GenericAttributesPlugin;
import fr.paris.lutece.portal.service.plugin.Plugin;
import fr.paris.lutece.portal.service.plugin.PluginService;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.util.sql.TransactionManager;

/**
 * Identifiers of the derived entry types: MAX( id_type ) + 1 from {@link EntryTypeDAO#DERIVED_ENTRY_TYPE_MIN_ID}, computed again when a
 * concurrent creation took it, so that derived entry types created at the same time never share an identifier.
 */
public class EntryTypeDerivedKeyTest extends LuteceTestCase
{
    private static final String BEAN_NAME = "genericattributes.test.entryTypeText";
    private static final int THREADS = 8;
    private static final int PER_THREAD = 5;

    private EntryType _parent;
    private final List<Integer> _listCreated = new ArrayList<>( );

    @BeforeEach
    protected void setUp( ) throws Exception
    {
        super.setUp( );
        _parent = EntryTypeHome.create( newEntryType( "parent", 0 ) );
    }

    @AfterEach
    protected void tearDown( ) throws Exception
    {
        for ( Integer nId : _listCreated )
        {
            EntryTypeHome.remove( nId );
        }

        EntryTypeHome.remove( _parent.getIdType( ) );
        super.tearDown( );
    }

    @Test
    public void testDerivedEntryTypesCreatedAtTheSameTimeGetDistinctIdentifiers( ) throws Exception
    {
        ExecutorService executor = Executors.newFixedThreadPool( THREADS );
        CountDownLatch start = new CountDownLatch( 1 );
        List<Future<List<Integer>>> results = new ArrayList<>( );

        try
        {
            for ( int nThread = 0; nThread < THREADS; nThread++ )
            {
                results.add( executor.submit( ( ) -> {
                    start.await( );

                    List<Integer> listIds = new ArrayList<>( );

                    for ( int i = 0; i < PER_THREAD; i++ )
                    {
                        listIds.add( createDerived( "concurrent" ).getIdType( ) );
                    }

                    return listIds;
                } ) );
            }

            start.countDown( );

            List<Integer> listAll = new ArrayList<>( );

            for ( Future<List<Integer>> result : results )
            {
                // an exception in a creation fails the test here
                listAll.addAll( result.get( 60, TimeUnit.SECONDS ) );
            }

            Set<Integer> setIds = new HashSet<>( listAll );
            assertEquals( THREADS * PER_THREAD, setIds.size( ), "no two derived entry types share an identifier" );

            for ( Integer nId : setIds )
            {
                assertTrue( nId >= EntryTypeDAO.DERIVED_ENTRY_TYPE_MIN_ID, "a derived entry type gets an id out of the range of the plugins" );

                EntryType stored = EntryTypeHome.findByPrimaryKey( nId );
                assertNotNull( stored, "every derived entry type is stored under its identifier" );
                assertTrue( stored.isDerived( ) );
                assertEquals( _parent.getIdType( ), stored.getIdTypeParent( ) );
            }

            assertEquals( THREADS * PER_THREAD, EntryTypeHome.countDerivedEntryTypes( _parent.getIdType( ) ) );
        }
        finally
        {
            executor.shutdownNow( );
        }
    }

    @Test
    public void testDerivedEntryTypeCreatedInsideATransaction( )
    {
        Plugin plugin = PluginService.getPlugin( GenericAttributesPlugin.PLUGIN_NAME );
        EntryType first = createDerived( "before" );

        TransactionManager.beginTransaction( plugin );

        EntryType second;

        try
        {
            second = createDerived( "inside a transaction" );
            TransactionManager.commitTransaction( plugin );
        }
        catch( RuntimeException e )
        {
            TransactionManager.rollBack( plugin, e );
            throw e;
        }

        assertTrue( second.getIdType( ) > first.getIdType( ), "two derived entry types get two increasing identifiers" );
        assertEquals( "inside a transaction", EntryTypeHome.findByPrimaryKey( second.getIdType( ) ).getTitle( ) );
    }

    private EntryType createDerived( String strTitle )
    {
        EntryType derived = newEntryType( strTitle, _parent.getIdType( ) );
        derived.setRegexPattern( "^[0-9]+$" );
        EntryTypeHome.create( derived );

        synchronized( _listCreated )
        {
            _listCreated.add( derived.getIdType( ) );
        }

        return derived;
    }

    private EntryType newEntryType( String strTitle, int nIdTypeParent )
    {
        EntryType entryType = new EntryType( );
        entryType.setTitle( strTitle );
        entryType.setBeanName( BEAN_NAME );
        entryType.setGroup( false );
        entryType.setComment( false );
        entryType.setMyLuteceUser( false );
        entryType.setPlugin( GenericAttributesPlugin.PLUGIN_NAME );
        entryType.setIdTypeParent( nIdTypeParent );
        return entryType;
    }
}
