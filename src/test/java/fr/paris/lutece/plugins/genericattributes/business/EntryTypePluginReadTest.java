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

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import fr.paris.lutece.test.LuteceTestCase;

/**
 * An entry read from the database carries the plugin of its entry type: the export of a form writes it, and the import recreates a derived entry type
 * missing on the target instance in the plugin it belongs to
 */
public class EntryTypePluginReadTest extends LuteceTestCase
{
    private static final String BEAN_NAME = "genericattributes.test.entryTypeText";
    private static final String PLUGIN_NAME = "genericattributes-test-plugin";
    private static final String RESOURCE_TYPE = "ENTRY_TYPE_PLUGIN_READ_TEST";
    private static final int ID_RESOURCE = 987654;
    private static final String REGEX = "^[0-9]{5}$";

    private EntryType _parent;
    private EntryType _derived;
    private Entry _entry;

    @BeforeEach
    protected void createEntry( )
    {
        _parent = EntryTypeHome.create( newEntryType( "parent", 0 ) );
        EntryType derived = newEntryType( "derived", _parent.getIdType( ) );
        derived.setRegexPattern( REGEX );
        _derived = EntryTypeHome.create( derived );

        _entry = new Entry( );
        _entry.setEntryType( _derived );
        _entry.setIdResource( ID_RESOURCE );
        _entry.setResourceType( RESOURCE_TYPE );
        _entry.setTitle( "Postal code" );
        _entry.setCode( "postal_code" );
        EntryHome.create( _entry );
    }

    @AfterEach
    protected void removeEntry( )
    {
        EntryHome.remove( _entry.getIdEntry( ) );
        EntryTypeHome.remove( _derived.getIdType( ) );
        EntryTypeHome.remove( _parent.getIdType( ) );
    }

    /**
     * The entry found by its primary key carries the plugin of its derived entry type with its parent and regular expression
     */
    @Test
    public void testEntryFoundByPrimaryKeyCarriesThePluginOfItsEntryType( )
    {
        assertEntryType( EntryHome.findByPrimaryKey( _entry.getIdEntry( ) ).getEntryType( ) );
    }

    /**
     * The entries found by a filter (the questions of a form) and by a list of identifiers carry it too
     */
    @Test
    public void testEntriesFoundByFilterAndByListCarryThePluginOfTheirEntryType( )
    {
        EntryFilter filter = new EntryFilter( );
        filter.setIdResource( ID_RESOURCE );
        filter.setResourceType( RESOURCE_TYPE );
        List<Entry> listEntries = EntryHome.getEntryList( filter );
        assertEquals( 1, listEntries.size( ) );
        assertEntryType( listEntries.get( 0 ).getEntryType( ) );

        List<Entry> listByIds = EntryHome.findByPrimaryKeyList( List.of( _entry.getIdEntry( ) ) );
        assertEquals( 1, listByIds.size( ) );
        assertEntryType( listByIds.get( 0 ).getEntryType( ) );

        List<Entry> listWithoutParent = EntryHome.findEntriesWithoutParent( ID_RESOURCE, RESOURCE_TYPE );
        assertEquals( 1, listWithoutParent.size( ) );
        assertEntryType( listWithoutParent.get( 0 ).getEntryType( ) );
    }

    private void assertEntryType( EntryType entryType )
    {
        assertEquals( _derived.getIdType( ), entryType.getIdType( ) );
        assertEquals( PLUGIN_NAME, entryType.getPlugin( ) );
        assertEquals( _parent.getIdType( ), entryType.getIdTypeParent( ) );
        assertEquals( REGEX, entryType.getRegexPattern( ) );
    }

    private EntryType newEntryType( String strTitle, int nIdTypeParent )
    {
        EntryType entryType = new EntryType( );
        entryType.setTitle( strTitle );
        entryType.setBeanName( BEAN_NAME );
        entryType.setGroup( false );
        entryType.setComment( false );
        entryType.setMyLuteceUser( false );
        entryType.setPlugin( PLUGIN_NAME );
        entryType.setIdTypeParent( nIdTypeParent );
        return entryType;
    }
}
