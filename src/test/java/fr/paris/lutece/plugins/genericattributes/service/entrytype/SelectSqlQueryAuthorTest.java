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
package fr.paris.lutece.plugins.genericattributes.service.entrytype;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import fr.paris.lutece.plugins.genericattributes.business.Entry;
import fr.paris.lutece.portal.business.user.AdminUser;
import fr.paris.lutece.test.AdminUserUtils;
import fr.paris.lutece.test.LuteceTestCase;
import fr.paris.lutece.test.mocks.MockHttpServletRequest;

/**
 * The SQL query of a "SQL list" question is written or changed by a level 0 administrator only, as one single SELECT statement (G03-1)
 */
public class SelectSqlQueryAuthorTest extends LuteceTestCase
{
    private static final String QUERY = "SELECT id_entry, title FROM genatt_entry";
    private static final String OTHER_QUERY = "SELECT id_field, title FROM genatt_field";

    @Test
    public void testSingleSelect( )
    {
        assertTrue( AbstractEntryTypeSelectSQL.isSingleSelect( QUERY ) );
        assertTrue( AbstractEntryTypeSelectSQL.isSingleSelect( "  select a, b from t where c = 1 ; " ) );
        assertFalse( AbstractEntryTypeSelectSQL.isSingleSelect( "DELETE FROM t" ) );
        assertFalse( AbstractEntryTypeSelectSQL.isSingleSelect( "SELECT 1, 2; DELETE FROM t" ) );
        assertFalse( AbstractEntryTypeSelectSQL.isSingleSelect( "SELECTED_VIEW" ) );
        assertFalse( AbstractEntryTypeSelectSQL.isSingleSelect( "SELECT a, b FROM t INTO OUTFILE '/tmp/x'" ) );
        assertFalse( AbstractEntryTypeSelectSQL.isSingleSelect( "SELECT a, b FROM t FOR UPDATE" ) );
        assertFalse( AbstractEntryTypeSelectSQL.isSingleSelect( null ) );
    }

    @Test
    public void testAgentCanNotChangeTheQuery( )
    {
        Entry entry = entry( QUERY );

        String strUrl = new TestEntryTypeSelectSQL( ).getRequestData( entry, request( agent( 1 ), OTHER_QUERY, "Changed" ), Locale.FRENCH );

        assertNotNull( strUrl );
        assertEquals( QUERY, entry.getComment( ) );
        assertEquals( "Question", entry.getTitle( ) );
    }

    @Test
    public void testAgentKeepsTheQueryAndChangesTheTitle( )
    {
        Entry entry = entry( QUERY );

        String strUrl = new TestEntryTypeSelectSQL( ).getRequestData( entry, request( agent( 1 ), QUERY, "Changed" ), Locale.FRENCH );

        assertNull( strUrl );
        assertEquals( "Changed", entry.getTitle( ) );
        assertEquals( QUERY, entry.getComment( ) );
    }

    @Test
    public void testAdministratorChangesTheQuery( )
    {
        Entry entry = entry( QUERY );

        assertNull( new TestEntryTypeSelectSQL( ).getRequestData( entry, request( agent( 0 ), OTHER_QUERY, "Changed" ), Locale.FRENCH ) );
        assertEquals( OTHER_QUERY, entry.getComment( ) );

        assertNotNull( new TestEntryTypeSelectSQL( ).getRequestData( entry, request( agent( 0 ), "DELETE FROM genatt_field", "Changed" ),
                Locale.FRENCH ) );
        assertEquals( OTHER_QUERY, entry.getComment( ) );
    }

    private static AdminUser agent( int nLevel )
    {
        AdminUser user = new AdminUser( );
        user.setUserLevel( nLevel );
        return user;
    }

    private static Entry entry( String strQuery )
    {
        Entry entry = new Entry( );
        entry.setFields( new ArrayList<>( ) );
        entry.setTitle( "Question" );
        entry.setComment( strQuery );
        return entry;
    }

    private static MockHttpServletRequest request( AdminUser user, String strQuery, String strTitle )
    {
        MockHttpServletRequest request = new MockHttpServletRequest( );
        request.addParameter( IEntryTypeService.PARAMETER_TITLE, strTitle );
        request.addParameter( IEntryTypeService.PARAMETER_COMMENT, strQuery );
        AdminUserUtils.registerAdminUserWithRight( request, user, "FORMS_MANAGEMENT" );
        return request;
    }

    private static final class TestEntryTypeSelectSQL extends AbstractEntryTypeSelectSQL
    {
        @Override
        public String getTemplateHtmlForm( Entry entry, boolean bDisplayFront )
        {
            return "";
        }

        @Override
        public String getTemplateCreate( Entry entry, boolean bDisplayFront )
        {
            return "";
        }

        @Override
        public String getTemplateModify( Entry entry, boolean bDisplayFront )
        {
            return "";
        }
    }
}
